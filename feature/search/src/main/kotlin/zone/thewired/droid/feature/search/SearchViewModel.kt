package zone.thewired.droid.feature.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** How long the reader must stop typing before the query is sent. */
private val DEBOUNCE = 350.milliseconds

/** How long the results are kept after the screen stops collecting them, to survive a rotation. */
private val STOP_TIMEOUT = 5.seconds

/** The shortest query, once trimmed, that is worth a request. */
private const val MIN_QUERY_LENGTH = 2

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "SearchViewModel"

/**
 * Holds the search of one account: the text being typed, what the server found for it, and the account's
 * local changes laid over the found posts (optimistic favourites, boosts, bookmarks and reactions, and
 * voted polls), which every screen of the account shares. It is built with the account's `storageKey`,
 * the same way as the timeline's view model.
 */
@HiltViewModel(assistedFactory = SearchViewModel.Factory::class)
public class SearchViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
        store: PostStore,
        /** Where the view model writes its breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The search view model of the account whose key is [account]. */
            public fun create(account: String): SearchViewModel
        }

        /** How many times the reader asked to run the current query again. */
        private val retries = MutableStateFlow(0)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<PostNavigationEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** What the reader's taps on the found posts do. */
        private val feed =
            PostFeed(
                account = AccountKey.parse(account),
                store = store,
                session = { sessionLookup.await() },
                scope = viewModelScope,
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /** The text of the search field; the screen's text field edits it directly, so no keystroke is lost. */
        public val query: TextFieldState = TextFieldState()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        /** What the search found for the query once the reader stopped typing, with local changes applied. */
        public val state: StateFlow<SearchUiState> =
            combine(searches(), feed.overrides) { found, _ -> found.overlaid() }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT.inWholeMilliseconds),
                    SearchUiState.Idle,
                )

        /** Runs the current query again, such as after a failure. */
        public fun onRetry() {
            retries.update { it + 1 }
        }

        /** Does what [action] asks on [post]. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            feed.onPostAction(post = post, action = action)
        }

        /**
         * What each trimmed query, once the reader pauses, leads to: idle while it is short, otherwise
         * searching and then the answer. A newer query or a retry cancels the request still running.
         */
        @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
        private fun searches(): Flow<SearchUiState> =
            combine(
                snapshotFlow { query.text.toString() }.debounce(DEBOUNCE).map { it.trim() }.distinctUntilChanged(),
                retries,
            ) { text, _ -> text }
                .transformLatest { text ->
                    if (text.length < MIN_QUERY_LENGTH) {
                        emit(SearchUiState.Idle)
                    } else {
                        emit(SearchUiState.Searching)
                        emit(search(text))
                    }
                }

        /** What the server finds for [text]; without a session the account counts as signed out. */
        private suspend fun search(text: String): SearchUiState {
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return SearchUiState.Failed(SessionError.Unauthorized)
            }
            debug("search requested (${text.length} chars)")
            return when (val outcome = session.search.search(text)) {
                is Outcome.Success -> {
                    val found = outcome.value
                    debug(
                        "results arrived: ${found.accounts.size} accounts, ${found.posts.size} posts, " +
                            "${found.hashtags.size} hashtags",
                    )
                    feed.reconcile(found.posts)
                    SearchUiState.Results(found)
                }

                is Outcome.Failure -> {
                    debug("search failed: ${outcome.error}")
                    SearchUiState.Failed(outcome.error)
                }
            }
        }

        /** This state with the local changes laid over the posts it holds. */
        private fun SearchUiState.overlaid(): SearchUiState {
            if (this !is SearchUiState.Results) return this
            return SearchUiState.Results(results.copy(posts = results.posts.map(feed::overlay)))
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
