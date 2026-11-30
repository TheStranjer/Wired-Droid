package zone.thewired.droid.feature.timeline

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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostInteractions
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostAction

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

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<TimelineEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** The optimistic interactions, created once the session is known. */
        private val interactions: Deferred<PostInteractions?> =
            viewModelScope.async { sessionLookup.await()?.let { PostInteractions(it.interactions, viewModelScope) } }

        /** The timeline being shown. */
        public val kind: StateFlow<TimelineKind> = kindState.asStateFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<TimelineEvent> = eventChannel.receiveAsFlow()

        /** The posts of the shown timeline, with the local changes applied. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val posts: Flow<PagingData<Post>> =
            combine(
                kindState
                    .flatMapLatest { shown -> sessionPager { cursor -> load(shown, cursor) }.flow }
                    .cachedIn(viewModelScope),
                interactionOverrides(),
                pollOverrides,
            ) { data, _, polls -> data.map { post -> overlay(post, polls) } }

        init {
            viewModelScope.launch {
                interactions.await()?.run { errors.collect { send(TimelineEvent.ShowError(it)) } }
            }
        }

        /** Shows [kind], when both it and the shown timeline are one of home, local and federated. */
        public fun selectKind(kind: TimelineKind) {
            kindState.update { shown -> if (shown.isSwitchable() && kind.isSwitchable()) kind else shown }
        }

        /** Does what [action] asks on [post]: toggles and votes change it, the rest becomes an event. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            when (action) {
                PostAction.ToggleBoost -> withInteractions { it.toggleBoost(post) }

                PostAction.ToggleFavourite -> withInteractions { it.toggleFavourite(post) }

                PostAction.ToggleBookmark -> withInteractions { it.toggleBookmark(post) }

                is PostAction.Vote -> vote(post, action.choices)

                PostAction.OpenThread, is PostAction.OpenAuthor, PostAction.Reply, is PostAction.OpenMedia,
                is PostAction.OpenLink,
                -> action.toNavigationEvent(post)?.let(::send)
            }
        }

        /** One page of the timeline [shown] at [cursor]; without a session the account counts as signed out. */
        private suspend fun load(
            shown: TimelineKind,
            cursor: Cursor?,
        ): Outcome<Page<Post>> {
            val session = sessionLookup.await() ?: return Outcome.Failure(SessionError.Unauthorized)
            return session.timelines.timeline(shown, cursor)
        }

        /** The locally changed posts; empty when there is no session. */
        private fun interactionOverrides(): Flow<Map<String, Post>> =
            flow {
                val current = interactions.await()
                if (current == null) emit(emptyMap()) else emitAll(current.overrides)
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
                    is Outcome.Success -> pollOverrides.update { it + (post.id to outcome.value) }
                    is Outcome.Failure -> send(TimelineEvent.ShowError(outcome.error))
                    null -> send(TimelineEvent.ShowError(SessionError.Unauthorized))
                }
            }
        }

        /** Queues [event] for the screen. */
        private fun send(event: TimelineEvent) {
            eventChannel.trySend(event)
        }

        /** Whether this is a timeline the reader may switch to or from. */
        private fun TimelineKind.isSwitchable(): Boolean =
            this == TimelineKind.Home || this == TimelineKind.Local || this == TimelineKind.Federated
    }
