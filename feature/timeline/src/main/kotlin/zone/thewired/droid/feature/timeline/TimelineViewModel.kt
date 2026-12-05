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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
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
import zone.thewired.droid.core.ui.post.PostFeed
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "TimelineViewModel"

/** The key the home timeline is saved under. */
private const val HOME_CACHE_KEY = "home"

/**
 * Holds one timeline of one account: which kind is shown, its pages, and the local changes laid over
 * them (optimistic favourites, boosts, bookmarks and reactions, and voted polls), which every screen of
 * the account shares. The home timeline is read through its saved copy, so it shows without a network.
 * It is built with the account's `storageKey` and the kind to start with; later screens copy this
 * assisted-injection pattern.
 */
@HiltViewModel(assistedFactory = TimelineViewModel.Factory::class)
public class TimelineViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        @Assisted initialKind: TimelineKind,
        sessions: SessionProvider,
        /** Live updates and the saved home timeline. */
        private val sources: TimelineSources,
        store: PostStore,
        signals: RefreshSignals,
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

        /** The key of the account, or null when [account] does not parse. */
        private val accountKey: AccountKey? = AccountKey.parse(account)

        /** What the screen shows besides the posts; every change goes through [update]. */
        private val stateFlow = MutableStateFlow(TimelineUiState(kind = initialKind))

        /** What the screen shows besides the posts. */
        public val state: StateFlow<TimelineUiState> = stateFlow.asStateFlow()

        /** The shown timeline, each value once. */
        private val shownKind: Flow<TimelineKind> = stateFlow.map { it.kind }.distinctUntilChanged()

        /** Where requests to load the list again wait until the screen collects them. */
        private val refreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** Where automatic refreshes wait until the screen collects them. */
        private val autoRefreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<PostNavigationEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { accountKey?.let { sessions.session(it) } }

        /** What the reader's taps on the posts do. */
        private val feed =
            PostFeed(
                account = accountKey,
                store = store,
                session = { sessionLookup.await() },
                scope = viewModelScope,
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /** Each item asks the screen to load the list again, as [showNew] does. */
        public val refreshRequests: Flow<Unit> = refreshChannel.receiveAsFlow()

        /**
         * Each item asks the screen to load the list again on its own: the app came back after a while, the
         * stream reconnected, or the account posted. The screen does so only when the reader is at the top,
         * so nobody loses their place.
         */
        public val autoRefreshes: Flow<Unit> = autoRefreshChannel.receiveAsFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        /** The posts of the shown timeline, with the local changes applied and the deleted posts left out. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val posts: Flow<PagingData<Post>> =
            combine(
                flow = shownKind.flatMapLatest { shown -> pages(shown) }.cachedIn(viewModelScope),
                flow2 = feed.overrides,
                flow3 = feed.deleted,
            ) { data, _, deleted -> data.filter { it.id !in deleted }.map(feed::overlay) }

        init {
            viewModelScope.launch {
                shownKind.liveEvents(accountKey, sources.hub).collect { stateFlow.countNewPost(it) }
            }
            viewModelScope.launch {
                val isAvailable = sessionLookup.await()?.run { capabilities.has(Capability.Scrobbles) } == true
                stateFlow.update { it.copy(isScrobbleAvailable = isAvailable) }
                debug("scrobbles available: $isAvailable")
            }
            accountKey?.let { key ->
                viewModelScope.launch { signals.signals.collect { onSignal(it, key) } }
                forgetSaved(key)
            }
            if (initialKind.isSwitchable()) viewModelScope.launch { loadLists() }
        }

        /** Shows [kind], when both it and the shown timeline are home, local, federated or a list. */
        public fun selectKind(kind: TimelineKind) {
            val previous = stateFlow.value.kind
            stateFlow.update { shown ->
                if (shown.kind.isSwitchable() && kind.isSwitchable() && kind != shown.kind) {
                    shown.copy(kind = kind, newCount = 0)
                } else {
                    shown
                }
            }
            if (stateFlow.value.kind != previous) debug("timeline switched to ${stateFlow.value.kind}")
        }

        /** Forgets the count of new posts and asks the screen to load the list again. */
        public fun showNew() {
            stateFlow.update { it.copy(newCount = 0) }
            refreshChannel.trySend(Unit)
        }

        /** The list started loading from the newest post again, so nothing counted so far waits any more. */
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

        /** Loads the reader's lists again, for when the reader comes back from managing them. */
        public fun refreshLists() {
            if (stateFlow.value.kind.isSwitchable()) viewModelScope.launch { loadLists() }
        }

        /** Loads the reader's lists for the switcher; a failure leaves the switcher without lists. */
        private suspend fun loadLists() {
            debug("lists requested")
            when (val outcome = sessionLookup.await()?.run { lists.lists() }) {
                is Outcome.Success -> {
                    debug("lists arrived: ${outcome.value.size}")
                    stateFlow.update { it.copy(lists = outcome.value) }
                }

                is Outcome.Failure -> {
                    debug("lists failed: ${outcome.error}")
                }

                null -> {
                    debug("lists skipped: no session")
                }
            }
        }

        /**
         * The pages of [shown]: the home timeline through its saved copy, every other one straight from the
         * server.
         */
        private fun pages(shown: TimelineKind): Flow<PagingData<Post>> {
            val key = accountKey
            return if (shown == TimelineKind.Home && key != null) {
                debug("home timeline read through the cache")
                sources.cache.pages(
                    account = key,
                    timeline = HOME_CACHE_KEY,
                    fetch = { cursor -> load(shown, cursor) },
                )
            } else {
                sessionPager { cursor -> load(shown, cursor) }.flow
            }
        }

        /**
         * Forgets in the saved timelines of the account [key] each post deleted while this view model lives,
         * whether the live updates or a screen of the account said so (both arrive through the feed).
         */
        private fun forgetSaved(key: AccountKey) {
            var forgotten = emptySet<String>()
            viewModelScope.launch {
                feed.deleted.collect { deleted ->
                    (deleted - forgotten).forEach { postId ->
                        debug("forgetting a deleted post in the saved timelines ($postId)")
                        sources.cache.forget(account = key, postKey = postId)
                    }
                    forgotten = deleted
                }
            }
        }

        /** Asks for an automatic refresh when [signal] concerns the shown timeline of the account [key]. */
        private fun onSignal(
            signal: RefreshSignal,
            key: AccountKey,
        ) {
            val isHome = stateFlow.value.kind == TimelineKind.Home
            signal.concerns(key = key, isHome = isHome)?.let { reason ->
                debug("auto refresh requested ($reason)")
                autoRefreshChannel.trySend(Unit)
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
            val outcome = session.timelines.timeline(shown, cursor).also { debug(it.describe()) }
            if (outcome is Outcome.Success) feed.reconcile(outcome.value.items)
            return outcome
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** Counts [event] when it is a new home post; other updates are not for this screen. */
internal fun MutableStateFlow<TimelineUiState>.countNewPost(event: StreamEvent) {
    if (event is StreamEvent.NewPost && event.timeline == TimelineKind.Home) {
        update { it.copy(newCount = it.newCount + 1) }
    }
}

/** What the log says a page request gave. */
internal fun Outcome<Page<*>>.describe(): String =
    when (this) {
        is Outcome.Success -> {
            val next = if (value.next == null) "absent" else "present"
            "page arrived: ${value.items.size} posts, next cursor $next"
        }

        is Outcome.Failure -> {
            "page failed: $error"
        }
    }

/**
 * Why this signal makes the shown timeline of the account [key] stale, or null when it does not. A
 * return concerns every timeline; a reconnect or a published post only the home one, where [isHome].
 */
internal fun RefreshSignal.concerns(
    key: AccountKey,
    isHome: Boolean,
): String? =
    when {
        this is RefreshSignal.Resumed -> "resumed after ${awayFor.inWholeSeconds}s"
        this is RefreshSignal.StreamReconnected && account == key && isHome -> "stream reconnected"
        this is RefreshSignal.PostPublished && account == key && isHome -> "own post published"
        else -> null
    }
