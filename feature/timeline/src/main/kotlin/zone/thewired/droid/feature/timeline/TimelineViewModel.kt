package zone.thewired.droid.feature.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostInteractions
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostMenuAction

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "TimelineViewModel"

/**
 * Holds one timeline of one account: which kind is shown, its pages, and the local changes laid over
 * them (optimistic favourites, boosts and bookmarks, and voted polls). It is built with the account's
 * `storageKey` and the kind to start with; later screens copy this assisted-injection pattern.
 */
@HiltViewModel(assistedFactory = TimelineViewModel.Factory::class)
public class TimelineViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        @Assisted initialKind: TimelineKind,
        sessions: SessionProvider,
        hub: StreamHub,
        /** Where the steps of loading and voting are noted for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account and a kind; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the timeline [initialKind] of the account whose key is [account]. */
            public fun create(
                account: String,
                initialKind: TimelineKind,
            ): TimelineViewModel
        }

        /** The timeline being shown, which a reader can change between home, local and federated. */
        private val kindState = MutableStateFlow(initialKind)

        /** The polls the account voted in during this session, by the id of the post that carries them. */
        private val pollOverrides = MutableStateFlow<Map<String, Poll>>(emptyMap())

        /** The ids of the posts deleted while the timeline was open. */
        private val deletedIds = MutableStateFlow<Set<String>>(emptySet())

        /** How many new posts arrived since the list was loaded. */
        private val newCountState = MutableStateFlow(0)

        /** Where requests to load the list again wait until the screen collects them. */
        private val refreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<TimelineEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** Whether the account's server keeps listens, so other ways to post include a scrobble. */
        public val hasScrobbles: StateFlow<Boolean> =
            flow { emit(sessionLookup.await()?.run { capabilities.has(Capability.Scrobbles) } == true) }
                .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = false)

        /** The optimistic interactions, created once the session is known. */
        private val interactions: Deferred<PostInteractions?> =
            viewModelScope.async { sessionLookup.await()?.let { PostInteractions(it.interactions, viewModelScope) } }

        /** The timeline being shown. */
        public val kind: StateFlow<TimelineKind> = kindState.asStateFlow()

        /** How many new posts arrived on the home timeline that the list does not show yet. */
        public val newCount: StateFlow<Int> = newCountState.asStateFlow()

        /** Each item asks the screen to load the list again, as [showNew] does. */
        public val refreshRequests: Flow<Unit> = refreshChannel.receiveAsFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<TimelineEvent> = eventChannel.receiveAsFlow()

        /** The posts of the shown timeline, with the local changes applied. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val posts: Flow<PagingData<Post>> =
            combine(
                flow =
                    kindState
                        .flatMapLatest { shown -> sessionPager { cursor -> load(shown, cursor) }.flow }
                        .cachedIn(viewModelScope),
                flow2 =
                    flow {
                        val current = interactions.await()
                        if (current == null) emit(emptyMap()) else emitAll(current.overrides)
                    },
                flow3 = pollOverrides,
                flow4 = deletedIds,
            ) { data, _, polls, deleted -> data.filter { it.id !in deleted }.map { post -> overlay(post, polls) } }

        init {
            viewModelScope.launch {
                interactions.await()?.run { errors.collect { send(TimelineEvent.ShowError(it)) } }
            }
            viewModelScope.launch { kindState.liveEvents(AccountKey.parse(account), hub).collect { onLiveEvent(it) } }
        }

        /** Shows [kind], when both it and the shown timeline are one of home, local and federated. */
        public fun selectKind(kind: TimelineKind) {
            val previous = kindState.value
            kindState.update { shown -> if (shown.isSwitchable() && kind.isSwitchable()) kind else shown }
            if (kindState.value != previous) {
                debug("timeline switched to ${kindState.value}")
                newCountState.value = 0
            }
        }

        /** Forgets the count of new posts and asks the screen to load the list again. */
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

                is PostAction.OpenLink -> {
                    viewModelScope.launch {
                        send(
                            action.link.toEvent(search = sessionLookup.await()?.search, log = log),
                        )
                    }
                }

                PostAction.OpenThread, is PostAction.OpenQuoted, is PostAction.OpenAuthor, PostAction.Reply,
                PostAction.Quote, is PostAction.OpenEngagement,
                is PostAction.OpenMedia,
                -> {
                    action.toNavigationEvent(post)?.let(::send)
                }

                is PostMenuAction -> {
                    send(TimelineEvent.ShowError(SessionError.Unsupported(capability = null)))
                }
            }
        }

        /** Counts a new home post and hides a deleted one; other updates are not for this screen. */
        private fun onLiveEvent(event: StreamEvent) {
            when {
                event is StreamEvent.NewPost && event.timeline == TimelineKind.Home -> newCountState.update { it + 1 }
                event is StreamEvent.PostDeleted -> deletedIds.update { it + event.postId }
            }
        }

        /** One page of the timeline [shown] at [cursor]; without a session the account counts as signed out. */
        private suspend fun load(
            shown: TimelineKind,
            cursor: Cursor?,
        ): Outcome<Page<Post>> {
            debug("page requested ($shown, ${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            return session.timelines.timeline(shown, cursor).also(::notePage)
        }

        /** Notes in the log what a page request gave. */
        private fun notePage(outcome: Outcome<Page<*>>) {
            val next = if (outcome is Outcome.Success && outcome.value.next != null) "present" else "absent"
            when (outcome) {
                is Outcome.Success -> debug("page arrived: ${outcome.value.items.size} posts, next cursor $next")
                is Outcome.Failure -> debug("page failed: ${outcome.error}")
            }
        }

        /** [post] with the local changes to it and to its poll laid over it. */
        private suspend fun overlay(
            post: Post,
            polls: Map<String, Poll>,
        ): Post {
            val applied = interactions.await()?.apply(post) ?: post
            return applied.copy(poll = polls[post.id] ?: applied.poll)
        }

        /** Runs [toggle] on the interactions, or tells the reader that the account is signed out. */
        private fun withInteractions(toggle: (PostInteractions) -> Unit) {
            viewModelScope.launch {
                val current = interactions.await()
                if (current == null) send(TimelineEvent.ShowError(SessionError.Unauthorized)) else toggle(current)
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
                        send(TimelineEvent.ShowError(outcome.error))
                    }

                    null -> {
                        send(TimelineEvent.ShowError(SessionError.Unauthorized))
                    }
                }
            }
        }

        /** Queues [event] for the screen. */
        private fun send(event: TimelineEvent) {
            eventChannel.trySend(event)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
