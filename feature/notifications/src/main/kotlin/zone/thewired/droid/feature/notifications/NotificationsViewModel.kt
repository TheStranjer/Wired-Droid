package zone.thewired.droid.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostInteractions
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.ui.post.PostAction

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "NotificationsViewModel"

/**
 * Holds the notifications of one account: their pages, and the local changes laid over the posts
 * they carry (optimistic favourites, boosts and bookmarks, and voted polls). It is built with the
 * account's `storageKey`, like the timeline's view model.
 */
@HiltViewModel(assistedFactory = NotificationsViewModel.Factory::class)
public class NotificationsViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
        hub: StreamHub,
        /** The unread counts, cleared when the newest notifications are loaded. */
        private val unread: UnreadNotifications,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the notifications of the account whose key is [account]. */
            public fun create(account: String): NotificationsViewModel
        }

        /** The polls the account voted in during this session, by the id of the post that carries them. */
        private val pollOverrides = MutableStateFlow<Map<String, Poll>>(emptyMap())

        /** How many notifications arrived since the list was loaded. */
        private val newCountState = MutableStateFlow(0)

        /** Where requests to load the list again wait until the screen collects them. */
        private val refreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<NotificationsEvent>(Channel.BUFFERED)

        /** The key of the account, or null when [account] does not parse. */
        private val accountKey: AccountKey? = AccountKey.parse(account)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { accountKey?.let { sessions.session(it) } }

        /** The optimistic interactions, created once the session is known. */
        private val interactions: Deferred<PostInteractions?> =
            viewModelScope.async { sessionLookup.await()?.let { PostInteractions(it.interactions, viewModelScope) } }

        /** How many notifications arrived that the list does not show yet. */
        public val newCount: StateFlow<Int> = newCountState.asStateFlow()

        /** Each item asks the screen to load the list again, as [showNew] does. */
        public val refreshRequests: Flow<Unit> = refreshChannel.receiveAsFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<NotificationsEvent> = eventChannel.receiveAsFlow()

        /** The notifications, with the local changes applied to the posts they carry. */
        public val notifications: Flow<PagingData<Notification>> =
            combine(
                sessionPager { cursor -> load(cursor) }.flow.cachedIn(viewModelScope),
                interactionOverrides(),
                pollOverrides,
            ) { data, _, polls -> data.map { notification -> overlay(notification, polls) } }

        init {
            viewModelScope.launch {
                interactions.await()?.run { errors.collect { send(NotificationsEvent.ShowError(it)) } }
            }
            accountKey?.let { key ->
                viewModelScope.launch {
                    hub
                        .events(key)
                        .filterIsInstance<StreamEvent.NewNotification>()
                        .collect { newCountState.update { count -> count + 1 } }
                }
            }
        }

        /** Forgets the count of new notifications and asks the screen to load the list again. */
        public fun showNew() {
            newCountState.value = 0
            refreshChannel.trySend(Unit)
        }

        /** Does what [action] asks on [post]: toggles and votes change it, the rest becomes an event. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            when (action) {
                PostAction.ToggleBoost -> {
                    withInteractions { it.toggleBoost(post) }
                }

                PostAction.ToggleFavourite -> {
                    withInteractions { it.toggleFavourite(post) }
                }

                PostAction.ToggleBookmark -> {
                    withInteractions { it.toggleBookmark(post) }
                }

                is PostAction.ToggleReaction -> {
                    withInteractions {
                        it.toggleReaction(post = post, emoji = action.emoji, url = action.url)
                    }
                }

                is PostAction.Vote -> {
                    vote(post, action.choices)
                }

                PostAction.OpenThread, is PostAction.OpenQuoted, is PostAction.OpenAuthor, PostAction.Reply,
                PostAction.Quote, is PostAction.OpenEngagement,
                is PostAction.OpenMedia,
                -> {
                    action.toNavigationEvent(post)?.let(::send)
                }

                is PostAction.OpenLink -> {
                    viewModelScope.launch {
                        send(
                            action.link.toEvent(search = sessionLookup.await()?.search, log = log),
                        )
                    }
                }
            }
        }

        /** Opens the profile of [author], the account a notification is about. */
        public fun onOpenAccount(author: Author) {
            send(NotificationsEvent.OpenProfile(accountId = author.id))
        }

        /**
         * One page of notifications at [cursor]; without a session the account counts as signed out.
         * Loading the newest page marks its notifications read.
         */
        private suspend fun load(cursor: Cursor?): Outcome<Page<Notification>> {
            debug("page requested (${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            val outcome = session.notifications.notifications(cursor).also(::notePage)
            if (cursor == null) unread.markNewestRead(key = accountKey, outcome = outcome, note = ::debug)
            return outcome
        }

        /** The locally changed posts; empty when there is no session. */
        private fun interactionOverrides(): Flow<Map<String, Post>> =
            flow {
                val current = interactions.await()
                if (current == null) emit(emptyMap()) else emitAll(current.overrides)
            }

        /** [notification] with the local changes to its post and to that post's poll laid over it. */
        private suspend fun overlay(
            notification: Notification,
            polls: Map<String, Poll>,
        ): Notification {
            val post = notification.post ?: return notification
            val applied = interactions.await()?.apply(post) ?: post
            return notification.copy(post = applied.copy(poll = polls[post.id] ?: applied.poll))
        }

        /** Runs [toggle] on the interactions, or tells the reader that the account is signed out. */
        private fun withInteractions(toggle: (PostInteractions) -> Unit) {
            viewModelScope.launch {
                val current = interactions.await()
                if (current == null) send(NotificationsEvent.ShowError(SessionError.Unauthorized)) else toggle(current)
            }
        }

        /** Votes for [choices] in the poll of [post] and keeps the poll the server answers with. */
        private fun vote(
            post: Post,
            choices: List<Int>,
        ) {
            val poll = post.poll ?: return
            viewModelScope.launch {
                val session = sessionLookup.await()
                val outcome = session?.run { publishing.vote(pollId = poll.id, choices = choices) }
                when (outcome) {
                    is Outcome.Success -> {
                        pollOverrides.update { it + (post.id to outcome.value) }
                    }

                    is Outcome.Failure -> {
                        debug("vote failed: ${outcome.error}")
                        send(NotificationsEvent.ShowError(outcome.error))
                    }

                    null -> {
                        send(NotificationsEvent.ShowError(SessionError.Unauthorized))
                    }
                }
            }
        }

        /** Queues [event] for the screen. */
        private fun send(event: NotificationsEvent) {
            eventChannel.trySend(event)
        }

        /** Notes in the log what a page request gave. */
        private fun notePage(outcome: Outcome<Page<*>>) {
            val next = if (outcome is Outcome.Success && outcome.value.next != null) "present" else "absent"
            when (outcome) {
                is Outcome.Success -> {
                    val count = outcome.value.items.size
                    debug("page arrived: $count notifications, next cursor $next")
                }

                is Outcome.Failure -> {
                    debug("page failed: ${outcome.error}")
                }
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/**
 * Marks everything up to the first notification of [outcome], the newest page of the account [key], as
 * read, and tells [note]. A failed or empty page marks nothing.
 */
internal suspend fun UnreadNotifications.markNewestRead(
    key: AccountKey?,
    outcome: Outcome<Page<Notification>>,
    note: (String) -> Unit,
) {
    val newest = (outcome as? Outcome.Success)?.run { value.items.firstOrNull() } ?: return
    key?.let { reader ->
        markRead(key = reader, newestId = newest.id)
        note("marked read up to ${newest.id}")
    }
}
