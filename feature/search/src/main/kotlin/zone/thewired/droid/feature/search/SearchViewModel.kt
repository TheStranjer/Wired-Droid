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
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SearchType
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

/** What asking for a next page answers when the account has no session. */
private val SIGNED_OUT = Outcome.Failure(SessionError.Unauthorized)

/**
 * Holds the search of one account: the text being typed, the picked tab, what the server found, and the account's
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

        /** The query and the results last shown for it, so a refresh can keep them on screen. */
        private var lastShown: Pair<String, SearchUiState.Results>? = null

        /** Whether the next run of the query is a refresh of the results shown. */
        private var isRefreshPending: Boolean = false

        /** The queries the search key asked to run at once. */
        private val submitted = MutableSharedFlow<String>(extraBufferCapacity = 1)

        /** The tab the reader picked. */
        private val tabState = MutableStateFlow(SearchTab.All)

        /** The pages loaded after the first answer. */
        private val more = MutableStateFlow(MorePages())

        /** The next-page request last started, so a new answer can cancel it. */
        private var moreJob: Job? = null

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

        /** Which kind of result the screen shows. */
        public val tab: StateFlow<SearchTab> = tabState.asStateFlow()

        /**
         * What the search found for the query, once the reader stopped typing or pressed the search key, with
         * the pages loaded since and local changes applied, and the deleted posts left out.
         */
        public val state: StateFlow<SearchUiState> =
            combine(
                flow = searches(),
                flow2 = more,
                flow3 = feed.overrides,
                flow4 = feed.deleted,
            ) { found, pages, _, deleted -> found.shownWith(more = pages, deleted = deleted, feed = feed) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT.inWholeMilliseconds),
                    SearchUiState.Idle,
                )

        /** Runs the current query again, such as after a failure. */
        public fun onRetry() {
            retries.update { it + 1 }
        }

        /** Runs the current query again while its results stay on screen; without results it does nothing. */
        public fun refresh() {
            if (lastShown == null) return
            debug("refresh requested")
            isRefreshPending = true
            retries.update { it + 1 }
        }

        /** Shows only the kind of result [tab] names; what was found stays, so nothing is requested. */
        public fun selectTab(tab: SearchTab) {
            tabState.value = tab
            debug("tab selected: ${tab.name.lowercase()}")
        }

        /**
         * Runs the query in the field at once, without waiting for the reader to pause; the keyboard's search
         * key calls it.
         */
        public fun searchNow() {
            debug("search key pressed")
            submitted.tryEmit(query.text.toString())
        }

        /** Loads the next page of the results of [type], when that kind may have more and no page is on its way. */
        public fun loadMore(type: SearchType) {
            val shown = state.value as? SearchUiState.Results ?: return
            if (type !in shown.moreTypes || shown.loadingType != null) return
            val offset = shown.results.count(type)
            val text = more.value.query
            more.update { it.copy(loading = type, error = null) }
            debug("more requested (${type.name.lowercase()}, offset $offset)")
            moreJob =
                viewModelScope.launch {
                    val search = sessionLookup.await()?.search
                    val outcome = search?.searchPage(query = text, type = type, offset = offset) ?: SIGNED_OUT
                    debug(moreNote(outcome))
                    if (outcome is Outcome.Success) feed.reconcile(outcome.value.posts)
                    more.update { it.appended(type, outcome) }
                }
        }

        /** Does what [action] asks on [post]. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            feed.onPostAction(post = post, action = action)
        }

        /**
         * What each trimmed query, once the reader pauses or presses the search key, leads to: idle while it is
         * short, otherwise searching and then the answer. A newer query, a retry or a refresh cancels the request
         * still running.
         */
        @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
        private fun searches(): Flow<SearchUiState> =
            combine(
                merge(snapshotFlow { query.text.toString() }.debounce(DEBOUNCE), submitted)
                    .map { it.trim() }
                    .distinctUntilChanged(),
                retries,
            ) { text, _ -> text }
                .transformLatest { text ->
                    if (text.length < MIN_QUERY_LENGTH) {
                        lastShown = null
                        emit(SearchUiState.Idle)
                    } else {
                        runQuery(text)
                    }
                }

        /**
         * Emits what running the query [text] leads to. A refresh keeps the results already shown for it
         * on screen meanwhile, and keeps them with the reason if it fails.
         */
        private suspend fun FlowCollector<SearchUiState>.runQuery(text: String) {
            val shown = lastShown?.takeIf { (shownText, _) -> isRefreshPending && shownText == text }?.second
            isRefreshPending = false
            emit(shown?.copy(isRefreshing = true, refreshError = null) ?: SearchUiState.Searching)
            val answer = search(text)
            val next =
                if (shown != null && answer is SearchUiState.Failed) {
                    debug("refresh failed: ${answer.error}")
                    shown.copy(refreshError = answer.error)
                } else {
                    answer
                }
            if (next is SearchUiState.Results) lastShown = text to next.copy(isRefreshing = false)
            emit(next)
        }

        /**
         * What the server finds for [text]; without a session the account counts as signed out. A full handle is
         * looked up alongside the search, so the reader waits for the slower of the two, not for both.
         */
        private suspend fun search(text: String): SearchUiState {
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return SearchUiState.Failed(SessionError.Unauthorized)
            }
            debug("search requested (${text.length} chars)")
            return coroutineScope {
                val handle = lookupHandle(text)
                val lookup = handle?.let { async { session.search.resolveAccount(text) } }
                debug(if (handle == null) "not a full handle, no lookup" else "handle query, resolving alongside")
                when (val outcome = session.search.search(text)) {
                    is Outcome.Success -> {
                        answered(text = text, found = outcome.value, handle = handle, lookup = lookup)
                    }

                    is Outcome.Failure -> {
                        lookup?.cancel()
                        debug("search failed: ${outcome.error}")
                        SearchUiState.Failed(outcome.error)
                    }
                }
            }
        }

        /** The results for [text] once the search found [found], with the account [handle] names, if any, looked up. */
        private suspend fun answered(
            text: String,
            found: SearchResults,
            handle: Handle?,
            lookup: Deferred<Outcome<Author>>?,
        ): SearchUiState.Results {
            debug(
                "results arrived: ${found.accounts.size} accounts, ${found.posts.size} posts, " +
                    "${found.hashtags.size} hashtags",
            )
            feed.reconcile(found.posts)
            val shown =
                if (handle == null || lookup == null) {
                    SearchUiState.Results(found)
                } else {
                    lookedUp(found = found, handle = handle, lookup = lookup, note = ::debug)
                }
            moreJob?.cancel()
            more.value = MorePages(query = text)
            return shown
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/**
 * This state with the later pages of [more] added, the local changes of [feed] laid over its posts and the
 * [deleted] posts left out.
 */
internal fun SearchUiState.shownWith(
    more: MorePages,
    deleted: Set<String>,
    feed: PostFeed,
): SearchUiState {
    if (this !is SearchUiState.Results) return this
    val paged = withMore(more)
    val posts =
        paged.results.posts
            .filterNot { it.id in deleted }
            .map(feed::overlay)
    return paged.copy(results = paged.results.copy(posts = posts))
}

/** The breadcrumb that says how a next-page request ended. */
internal fun moreNote(outcome: Outcome<SearchResults>): String =
    when (outcome) {
        is Outcome.Success -> "more arrived"
        is Outcome.Failure -> "more failed: ${outcome.error}"
    }
