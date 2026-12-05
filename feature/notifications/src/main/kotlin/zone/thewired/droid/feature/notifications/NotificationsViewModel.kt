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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.core.protocol.session.valueOrNull
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostFeed
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "NotificationsViewModel"

/**
 * Holds the notifications of one account: their pages, and the local changes laid over the posts
 * they carry (optimistic favourites, boosts, bookmarks and reactions, and voted polls), which every
 * screen of the account shares. It is built with the account's `storageKey`, like the timeline's view
 * model. It reads notification groups where the server groups them, can be limited to some kinds
 * ([selectFilter]) and answers follow requests ([answerFollowRequest]).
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

        /** What the screen shows besides the notifications; every change goes through [update]. */
        private val stateFlow = MutableStateFlow(NotificationsUiState())

        /** What the screen shows besides the notifications. */
        public val state: StateFlow<NotificationsUiState> = stateFlow.asStateFlow()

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

        /** The follow requests answered on this screen. */
        private val answering =
            FollowRequestAnswers(
                scope = viewModelScope,
                session = { sessionLookup.await() },
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /** Each item asks the screen to load the list again, as [showNew] does. */
        public val refreshRequests: Flow<Unit> = refreshChannel.receiveAsFlow()

        /**
         * Each item asks the screen to load the list again on its own, because the app came back after a while
         * or the stream reconnected; the screen does so only when the reader is at the top.
         */
        public val autoRefreshes: Flow<Unit> = autoRefreshChannel.receiveAsFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        /** The chosen filter, once for each change of it; the pages follow it. */
        private val chosenFilter: Flow<NotificationFilter> = stateFlow.map { it.filter }.distinctUntilChanged()

        /**
         * The rows of the chosen kinds, with the local changes applied to the posts they carry; a new filter
         * starts over.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val notifications: Flow<PagingData<NotificationEntry>> =
            combine(
                chosenFilter
                    .flatMapLatest { filter -> sessionPager { cursor -> load(cursor, filter) }.flow }
                    .cachedIn(viewModelScope),
                feed.overrides,
            ) { data, _ ->
                data.map { entry -> entry.overlay { feed.overlay(it) } }
            }

        init {
            viewModelScope.launch {
                answering.answers.collect { answers -> stateFlow.update { it.copy(followAnswers = answers) } }
            }
            viewModelScope.launch {
                val filters = availableFilters(sessionLookup.await()?.capabilities ?: Capabilities.NONE)
                debug("filters: ${filters.joinToString { it.name }}")
                stateFlow.update { it.copy(filters = filters) }
            }
            accountKey?.let { key ->
                viewModelScope.launch {
                    hub
                        .events(key)
                        .filterIsInstance<StreamEvent.NewNotification>()
                        .collect { _ -> stateFlow.update { it.copy(newCount = it.newCount + 1) } }
                }
                viewModelScope.launch { signals.signals.collect { onSignal(it, key) } }
            }
        }

        /** Shows only the notifications [filter] stands for, from the newest. */
        public fun selectFilter(filter: NotificationFilter) {
            if (stateFlow.value.filter == filter) return
            debug("filter chosen: ${filter.name}")
            stateFlow.update { it.copy(filter = filter) }
        }

        /** Forgets the count of new notifications and asks the screen to load the list again. */
        public fun showNew() {
            stateFlow.update { it.copy(newCount = 0) }
            refreshChannel.trySend(Unit)
        }

        /** The list started loading from the newest notification again, so nothing counted so far waits any more. */
        public fun onRefreshStarted() {
            if (stateFlow.value.newCount != 0) debug("refresh started, new count cleared")
            stateFlow.update { it.copy(newCount = 0) }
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

        /** Answers the follow request of [author] with [answer]; see [FollowRequestAnswers]. */
        public fun answerFollowRequest(
            author: Author,
            answer: FollowAnswer,
        ) {
            answering.answer(author = author, answer = answer)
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
         * One page of rows of [filter]'s kinds at [cursor]: groups where the server groups notifications, single
         * notifications elsewhere. Without a session the account counts as signed out.
         */
        private suspend fun load(
            cursor: Cursor?,
            filter: NotificationFilter,
        ): Outcome<Page<NotificationEntry>> {
            debug("page requested (${if (cursor == null) "first" else "next"}, ${filter.name})")
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            val isNewestOfAll = cursor == null && filter == NotificationFilter.All
            return if (session.capabilities.has(Capability.GroupedNotifications)) {
                loadGroups(session = session, cursor = cursor, filter = filter, isNewestOfAll = isNewestOfAll)
            } else {
                loadSingles(session = session, cursor = cursor, filter = filter, isNewestOfAll = isNewestOfAll)
            }
        }

        /**
         * A page of single notifications. The posts of a page that arrives replace settled local changes, and the
         * newest page of all kinds marks its notifications read.
         */
        private suspend fun loadSingles(
            session: AccountSession,
            cursor: Cursor?,
            filter: NotificationFilter,
            isNewestOfAll: Boolean,
        ): Outcome<Page<NotificationEntry>> {
            val outcome =
                session.notifications.notifications(cursor = cursor, types = filter.types).also { debug(it.describe()) }
            if (outcome is Outcome.Success) feed.reconcile(outcome.value.items.mapNotNull(Notification::post))
            if (isNewestOfAll) unread.markNewestRead(key = accountKey, outcome = outcome, note = ::debug)
            return outcome.map { page -> page.withItems(page.items.map(Notification::asEntry)) }
        }

        /** A page of groups; the newest page of all kinds marks everything up to its newest group read. */
        private suspend fun loadGroups(
            session: AccountSession,
            cursor: Cursor?,
            filter: NotificationFilter,
            isNewestOfAll: Boolean,
        ): Outcome<Page<NotificationEntry>> {
            val outcome = session.notifications.groupedNotifications(cursor = cursor, types = filter.types)
            debug(outcome.describe())
            val groups = outcome.valueOrNull()?.items.orEmpty()
            feed.reconcile(groups.mapNotNull(NotificationGroup::post))
            val newest = groups.firstOrNull()?.newestId
            if (isNewestOfAll && newest != null && accountKey != null) {
                unread.markRead(key = accountKey, newestId = newest)
                debug("marked read up to $newest")
            }
            return outcome.map { page -> page.withItems(page.items.mapNotNull(NotificationGroup::asEntry)) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** What the log says about the page request that gave this outcome. */
internal fun Outcome<Page<*>>.describe(): String =
    when (this) {
        is Outcome.Success -> {
            val next = if (value.next != null) "present" else "absent"
            "page arrived: ${value.items.size} notifications, next cursor $next"
        }

        is Outcome.Failure -> {
            "page failed: $error"
        }
    }

/** This page with [items] in place of its own, keeping its cursors. */
internal fun <T, R> Page<T>.withItems(items: List<R>): Page<R> = Page(items = items, next = next, previous = previous)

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
