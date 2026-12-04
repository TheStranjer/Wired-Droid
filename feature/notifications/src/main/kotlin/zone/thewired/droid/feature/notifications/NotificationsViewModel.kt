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
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostFeed
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "NotificationsViewModel"

/**
 * Holds the notifications of one account: their pages, and the local changes laid over the posts
 * they carry (optimistic favourites, boosts, bookmarks and reactions, and voted polls), which every
 * screen of the account shares. It is built with the account's `storageKey`, like the timeline's view
 * model.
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
        store: PostStore,
        signals: RefreshSignals,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the notifications of the account whose key is [account]. */
            public fun create(account: String): NotificationsViewModel
        }

        /** How many notifications arrived since the list was loaded. */
        private val newCountState = MutableStateFlow(0)

        /** Where requests to load the list again wait until the screen collects them. */
        private val refreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** Where automatic refreshes wait until the screen collects them. */
        private val autoRefreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<PostNavigationEvent>(Channel.BUFFERED)

        /** The key of the account, or null when [account] does not parse. */
        private val accountKey: AccountKey? = AccountKey.parse(account)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { accountKey?.let { sessions.session(it) } }

        /** What the reader's taps on the posts of the notifications do. */
        private val feed =
            PostFeed(
                account = accountKey,
                store = store,
                session = { sessionLookup.await() },
                scope = viewModelScope,
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /** How many notifications arrived that the list does not show yet. */
        public val newCount: StateFlow<Int> = newCountState.asStateFlow()

        /** Each item asks the screen to load the list again, as [showNew] does. */
        public val refreshRequests: Flow<Unit> = refreshChannel.receiveAsFlow()

        /**
         * Each item asks the screen to load the list again on its own, because the app came back after a while
         * or the stream reconnected; the screen does so only when the reader is at the top.
         */
        public val autoRefreshes: Flow<Unit> = autoRefreshChannel.receiveAsFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        /** The notifications, with the local changes applied to the posts they carry. */
        public val notifications: Flow<PagingData<Notification>> =
            combine(sessionPager { cursor -> load(cursor) }.flow.cachedIn(viewModelScope), feed.overrides) { data, _ ->
                data.map { notification -> overlay(notification) }
            }

        init {
            accountKey?.let { key ->
                viewModelScope.launch {
                    hub
                        .events(key)
                        .filterIsInstance<StreamEvent.NewNotification>()
                        .collect { newCountState.update { count -> count + 1 } }
                }
                viewModelScope.launch { signals.signals.collect { onSignal(it, key) } }
            }
        }

        /** Forgets the count of new notifications and asks the screen to load the list again. */
        public fun showNew() {
            newCountState.value = 0
            refreshChannel.trySend(Unit)
        }

        /** The list started loading from the newest notification again, so nothing counted so far waits any more. */
        public fun onRefreshStarted() {
            if (newCountState.value != 0) debug("refresh started, new count cleared")
            newCountState.value = 0
        }

        /** Does what [action] asks on [post]. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            feed.onPostAction(post = post, action = action)
        }

        /** Opens the profile of [author], the account a notification is about. */
        public fun onOpenAccount(author: Author) {
            eventChannel.trySend(PostNavigationEvent.OpenProfile(accountId = author.id))
        }

        /** Asks for an automatic refresh when [signal] concerns the notifications of [key]. */
        private fun onSignal(
            signal: RefreshSignal,
            key: AccountKey,
        ) {
            val reason =
                when {
                    signal is RefreshSignal.Resumed -> "resumed after ${signal.awayFor.inWholeSeconds}s"
                    signal is RefreshSignal.StreamReconnected && signal.account == key -> "stream reconnected"
                    else -> null
                }
            reason?.let { cause ->
                debug("auto refresh requested ($cause)")
                autoRefreshChannel.trySend(Unit)
            }
        }

        /**
         * One page of notifications at [cursor]; without a session the account counts as signed out.
         * The posts of a page that arrives replace settled local changes, and loading the newest page
         * marks its notifications read.
         */
        private suspend fun load(cursor: Cursor?): Outcome<Page<Notification>> {
            debug("page requested (${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            val outcome = session.notifications.notifications(cursor).also(::notePage)
            if (outcome is Outcome.Success) feed.reconcile(outcome.value.items.mapNotNull(Notification::post))
            if (cursor == null) unread.markNewestRead(key = accountKey, outcome = outcome, note = ::debug)
            return outcome
        }

        /** [notification] with the local changes to its post laid over it. */
        private fun overlay(notification: Notification): Notification =
            notification.post?.let { notification.copy(post = feed.overlay(it)) } ?: notification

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
 * read, tells [note], and evicts what the page shows as seen. A failed or empty page marks nothing.
 */
internal suspend fun UnreadNotifications.markNewestRead(
    key: AccountKey?,
    outcome: Outcome<Page<Notification>>,
    note: (String) -> Unit,
) {
    val page = (outcome as? Outcome.Success)?.value ?: return
    val newest = page.items.firstOrNull() ?: return
    key?.let { reader ->
        markRead(key = reader, newestId = newest.id, loaded = page.items)
        note("marked read up to ${newest.id}")
    }
}
