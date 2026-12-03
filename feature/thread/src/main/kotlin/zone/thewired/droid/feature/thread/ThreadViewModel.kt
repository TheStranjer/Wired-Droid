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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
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

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ThreadViewModel"

/**
 * Holds one thread of one account: the posts before and after the one that was opened, with the
 * local changes laid over them (optimistic favourites, boosts and bookmarks, and voted polls). It is
 * built with the account's `storageKey` and the id of the post to open the thread at, and loads the
 * thread when it is created.
 */
@HiltViewModel(assistedFactory = ThreadViewModel.Factory::class)
public class ThreadViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("postId") private val postId: String,
        sessions: SessionProvider,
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

        /** The polls the account voted in during this session, by the id of the post that carries them. */
        private val pollOverrides = MutableStateFlow<Map<String, Poll>>(emptyMap())

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<ThreadEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** The optimistic interactions, created once the session is known. */
        private val interactions: Deferred<PostInteractions?> =
            viewModelScope.async { sessionLookup.await()?.let { PostInteractions(it.interactions, viewModelScope) } }

        /** What the screen shows: loading, the thread with the local changes applied, or why it failed. */
        public val state: StateFlow<ThreadUiState> =
            combine(fetched, interactionOverrides(), pollOverrides) { shown, _, polls -> overlayThread(shown, polls) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, ThreadUiState.Loading)

        /** What the screen should do once, such as opening a profile; each event arrives once. */
        public val events: Flow<ThreadEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                interactions.await()?.run { errors.collect { send(ThreadEvent.ShowError(it)) } }
            }
            load()
        }

        /** Fetches the thread again, unless it is being fetched right now. */
        public fun retry() {
            if (fetched.value !is ThreadUiState.Loading) load()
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
                            ThreadUiState.Loaded(outcome.value)
                        }

                        is Outcome.Failure -> {
                            debug("load failed: ${outcome.error}")
                            ThreadUiState.Failed(outcome.error)
                        }
                    }
            }
        }

        /** The locally changed posts; empty when there is no session. */
        private fun interactionOverrides(): Flow<Map<String, Post>> =
            flow {
                val current = interactions.await()
                if (current == null) emit(emptyMap()) else emitAll(current.overrides)
            }

        /** [shown] with the local changes laid over every post of a loaded thread. */
        private suspend fun overlayThread(
            shown: ThreadUiState,
            polls: Map<String, Poll>,
        ): ThreadUiState {
            if (shown !is ThreadUiState.Loaded) return shown
            val thread = shown.thread
            val changed =
                thread.copy(
                    ancestors = thread.ancestors.map { overlay(it, polls) },
                    focus = overlay(thread.focus, polls),
                    descendants = thread.descendants.map { overlay(it, polls) },
                )
            return ThreadUiState.Loaded(changed)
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
                if (current == null) send(ThreadEvent.ShowError(SessionError.Unauthorized)) else toggle(current)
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
                        send(ThreadEvent.ShowError(outcome.error))
                    }

                    null -> {
                        send(ThreadEvent.ShowError(SessionError.Unauthorized))
                    }
                }
            }
        }

        /** Queues [event] for the screen. */
        private fun send(event: ThreadEvent) {
            eventChannel.trySend(event)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
