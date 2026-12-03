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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostInteractions
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostAction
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
 * Holds the search of one account: the text being typed, what the server found for it, and the local
 * changes laid over the found posts (optimistic favourites, boosts and bookmarks, and voted polls).
 * It is built with the account's `storageKey`, the same way as the timeline's view model.
 */
@HiltViewModel(assistedFactory = SearchViewModel.Factory::class)
public class SearchViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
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

        /** The polls the account voted in during this session, by the id of the post that carries them. */
        private val pollOverrides = MutableStateFlow<Map<String, Poll>>(emptyMap())

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<SearchEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** The optimistic interactions, created once the session is known. */
        private val interactions: Deferred<PostInteractions?> =
            viewModelScope.async { sessionLookup.await()?.let { PostInteractions(it.interactions, viewModelScope) } }

        /** The text of the search field; the screen's text field edits it directly, so no keystroke is lost. */
        public val query: TextFieldState = TextFieldState()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<SearchEvent> = eventChannel.receiveAsFlow()

        /** What the search found for the query once the reader stopped typing, with local changes applied. */
        public val state: StateFlow<SearchUiState> =
            combine(searches(), interactionOverrides(), pollOverrides) { found, _, polls -> found.overlaid(polls) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT.inWholeMilliseconds),
                    SearchUiState.Idle,
                )

        init {
            viewModelScope.launch {
                interactions.await()?.run { errors.collect { send(SearchEvent.ShowError(it)) } }
            }
        }

        /** Runs the current query again, such as after a failure. */
        public fun onRetry() {
            retries.update { it + 1 }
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
            }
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
                    SearchUiState.Results(found)
                }

                is Outcome.Failure -> {
                    debug("search failed: ${outcome.error}")
                    SearchUiState.Failed(outcome.error)
                }
            }
        }

        /** The locally changed posts; empty when there is no session. */
        private fun interactionOverrides(): Flow<Map<String, Post>> =
            flow {
                val current = interactions.await()
                if (current == null) emit(emptyMap()) else emitAll(current.overrides)
            }

        /** This state with the local changes and the voted [polls] laid over the posts it holds. */
        private suspend fun SearchUiState.overlaid(polls: Map<String, Poll>): SearchUiState {
            if (this !is SearchUiState.Results) return this
            val current = interactions.await()
            val posts =
                results.posts.map { post ->
                    val applied = current?.apply(post) ?: post
                    applied.copy(poll = polls[post.id] ?: applied.poll)
                }
            return SearchUiState.Results(results.copy(posts = posts))
        }

        /** Runs [toggle] on the interactions, or tells the reader that the account is signed out. */
        private fun withInteractions(toggle: (PostInteractions) -> Unit) {
            viewModelScope.launch {
                val current = interactions.await()
                if (current == null) send(SearchEvent.ShowError(SessionError.Unauthorized)) else toggle(current)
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
                        send(SearchEvent.ShowError(outcome.error))
                    }

                    null -> {
                        send(SearchEvent.ShowError(SessionError.Unauthorized))
                    }
                }
            }
        }

        /** Queues [event] for the screen. */
        private fun send(event: SearchEvent) {
            eventChannel.trySend(event)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
