package zone.thewired.droid.feature.thread

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostFeed
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ThreadViewModel"

/**
 * Holds one thread of one account: the posts before and after the one that was opened, with the
 * account's local changes laid over them (optimistic favourites, boosts, bookmarks and reactions, and
 * voted polls), which every screen of the account shares. It is built with the account's `storageKey`
 * and the id of the post to open the thread at, loads the thread when it is created and fetches it
 * again when asked to refresh. A reply the account publishes to one of its posts is shown at once.
 */
@HiltViewModel(assistedFactory = ThreadViewModel.Factory::class)
public class ThreadViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("postId") private val postId: String,
        sessions: SessionProvider,
        store: PostStore,
        signals: RefreshSignals,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account and a post; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the thread around [postId], read as the account whose key is [account]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("postId") postId: String,
            ): ThreadViewModel
        }

        /** The thread as the server sent it, before the local changes. */
        private val fetched = MutableStateFlow<ThreadUiState>(ThreadUiState.Loading)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<PostNavigationEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** The key of the account, or null when it is malformed. */
        private val key: AccountKey? = AccountKey.parse(account)

        /** What the reader's taps on the posts do. */
        private val feed =
            PostFeed(
                account = key,
                store = store,
                session = { sessionLookup.await() },
                scope = viewModelScope,
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /**
         * What the screen shows: loading, the thread with the local changes applied and the deleted posts left
         * out, or why it failed.
         */
        public val state: StateFlow<ThreadUiState> =
            combine(fetched, feed.overrides, feed.deleted) { shown, _, deleted -> overlayThread(shown, deleted) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ThreadUiState.Loading)

        /** What the screen should do once, such as opening a profile; each event arrives once. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        init {
            load()
            viewModelScope.launch {
                signals.signals
                    .filterIsInstance<RefreshSignal.PostPublished>()
                    .filter { it.account == key }
                    .collect { onPublished(it.post) }
            }
        }

        /** Fetches the thread again, unless it is being fetched right now. */
        public fun retry() {
            if (fetched.value !is ThreadUiState.Loading) load()
        }

        /**
         * Fetches the thread again while the shown copy stays: a success replaces it, a failure keeps it and
         * says why. A thread that failed to load is loaded again from scratch; one still loading is left alone.
         */
        public fun refresh() {
            when (val shown = fetched.value) {
                is ThreadUiState.Loaded -> if (!shown.isRefreshing) refreshShown(shown)
                is ThreadUiState.Failed -> load()
                ThreadUiState.Loading -> Unit
            }
        }

        /** Does what [action] asks on [post]. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            feed.onPostAction(post = post, action = action)
        }

        /** Shows the loading state and fetches the thread. */
        private fun load() {
            fetched.value = ThreadUiState.Loading
            debug("load requested ($postId)")
            viewModelScope.launch {
                fetched.value =
                    when (val outcome = fetchThread()) {
                        is Outcome.Success -> {
                            arrived(outcome.value)
                        }

                        is Outcome.Failure -> {
                            debug("load failed: ${outcome.error}")
                            ThreadUiState.Failed(outcome.error)
                        }
                    }
            }
        }

        /** Fetches a newer copy of the thread while [shown] stays on screen. */
        private fun refreshShown(shown: ThreadUiState.Loaded) {
            fetched.value = shown.copy(isRefreshing = true, refreshError = null)
            debug("refresh requested ($postId)")
            viewModelScope.launch {
                fetched.value =
                    when (val outcome = fetchThread()) {
                        is Outcome.Success -> {
                            arrived(outcome.value)
                        }

                        is Outcome.Failure -> {
                            debug("refresh failed: ${outcome.error}")
                            shown.copy(isRefreshing = false, refreshError = outcome.error)
                        }
                    }
            }
        }

        /**
         * Shows [post], just published by this account, when it answers a post of the loaded thread: it is
         * added after the replies at once, then the thread is fetched again for the server's order.
         */
        private fun onPublished(post: Post) {
            val loaded = fetched.value as? ThreadUiState.Loaded ?: return
            val thread = loaded.thread
            val posts = thread.ancestors + thread.focus + thread.descendants
            if (posts.none { it.id == post.replyToId } || thread.descendants.any { it.id == post.id }) return
            debug("own reply arrived (${post.id}), refreshing")
            fetched.value = loaded.copy(thread = thread.copy(descendants = thread.descendants + post))
            refresh()
        }

        /** Asks the server for the thread; without a session the account counts as signed out. */
        private suspend fun fetchThread(): Outcome<PostThread> {
            val session = sessionLookup.await()
            if (session == null) debug("no session for the account")
            return session?.run { timelines.thread(postId) } ?: Outcome.Failure(SessionError.Unauthorized)
        }

        /** The state that shows [thread], fresh from the server; its posts replace settled local changes. */
        private fun arrived(thread: PostThread): ThreadUiState.Loaded {
            val posts = thread.ancestors + thread.focus + thread.descendants
            debug("thread arrived: ${posts.size} posts")
            feed.reconcile(posts)
            return ThreadUiState.Loaded(thread)
        }

        /**
         * [shown] with the local changes laid over every post of a loaded thread and the [deleted] posts left out;
         * a thread whose opened post was deleted shows as not found.
         */
        private fun overlayThread(
            shown: ThreadUiState,
            deleted: Set<String>,
        ): ThreadUiState {
            if (shown !is ThreadUiState.Loaded) return shown
            val thread = shown.thread
            if (thread.focus.id in deleted) return ThreadUiState.Failed(SessionError.NotFound)
            val changed =
                thread.copy(
                    ancestors = thread.ancestors.filterNot { it.id in deleted }.map(feed::overlay),
                    focus = feed.overlay(thread.focus),
                    descendants = thread.descendants.filterNot { it.id in deleted }.map(feed::overlay),
                )
            return shown.copy(thread = changed)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
