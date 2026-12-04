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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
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
 * and the id of the post to open the thread at, and loads the thread when it is created.
 */
@HiltViewModel(assistedFactory = ThreadViewModel.Factory::class)
public class ThreadViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("postId") private val postId: String,
        sessions: SessionProvider,
        store: PostStore,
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

        /** What the reader's taps on the posts do. */
        private val feed =
            PostFeed(
                account = AccountKey.parse(account),
                store = store,
                session = { sessionLookup.await() },
                scope = viewModelScope,
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /** What the screen shows: loading, the thread with the local changes applied, or why it failed. */
        public val state: StateFlow<ThreadUiState> =
            combine(fetched, feed.overrides) { shown, _ -> overlayThread(shown) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ThreadUiState.Loading)

        /** What the screen should do once, such as opening a profile; each event arrives once. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        init {
            load()
        }

        /** Fetches the thread again, unless it is being fetched right now. */
        public fun retry() {
            if (fetched.value !is ThreadUiState.Loading) load()
        }

        /** Does what [action] asks on [post]. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            feed.onPostAction(post = post, action = action)
        }

        /** Shows the loading state and fetches the thread; without a session the account counts as signed out. */
        private fun load() {
            fetched.value = ThreadUiState.Loading
            debug("load requested ($postId)")
            viewModelScope.launch {
                val session = sessionLookup.await()
                if (session == null) debug("no session for the account")
                val outcome = session?.run { timelines.thread(postId) } ?: Outcome.Failure(SessionError.Unauthorized)
                fetched.value =
                    when (outcome) {
                        is Outcome.Success -> {
                            val posts = outcome.value.ancestors.size + 1 + outcome.value.descendants.size
                            debug("thread arrived: $posts posts")
                            feed.reconcile(
                                outcome.value.ancestors + outcome.value.focus + outcome.value.descendants,
                            )
                            ThreadUiState.Loaded(outcome.value)
                        }

                        is Outcome.Failure -> {
                            debug("load failed: ${outcome.error}")
                            ThreadUiState.Failed(outcome.error)
                        }
                    }
            }
        }

        /** [shown] with the local changes laid over every post of a loaded thread. */
        private fun overlayThread(shown: ThreadUiState): ThreadUiState {
            if (shown !is ThreadUiState.Loaded) return shown
            val thread = shown.thread
            val changed =
                thread.copy(
                    ancestors = thread.ancestors.map(feed::overlay),
                    focus = feed.overlay(thread.focus),
                    descendants = thread.descendants.map(feed::overlay),
                )
            return ThreadUiState.Loaded(changed)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
