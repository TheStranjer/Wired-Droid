package zone.thewired.droid.feature.profile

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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostInteractions
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ProfileViewModel"

/** Writes one step of this view model to the log. */
internal fun LogSink.debug(message: String) {
    log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
}

/** [this] post with the local changes of [interactions] and the poll of [polls] laid over it. */
internal fun Post.overlaid(
    interactions: PostInteractions?,
    polls: Map<String, Poll>,
): Post {
    val applied = interactions?.apply(this) ?: this
    return applied.copy(poll = polls[id] ?: applied.poll)
}

/** The log line that says what a page request gave. */
internal fun pageNote(outcome: Outcome<Page<*>>): String =
    when (outcome) {
        is Outcome.Success -> {
            val cursorText = if (outcome.value.next == null) "absent" else "present"
            "page arrived: ${outcome.value.items.size} items, next cursor $cursorText"
        }

        is Outcome.Failure -> {
            "page failed: ${outcome.error}"
        }
    }

/**
 * Holds the profile of one account as another account sees it: the profile and its relationship, the
 * account's posts, and the local changes laid over them (optimistic favourites, boosts and bookmarks,
 * voted polls). It is built with the `storageKey` of the account that looks and the id of the account
 * that is looked at.
 */
@HiltViewModel(assistedFactory = ProfileViewModel.Factory::class)
public class ProfileViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("accountId") private val accountId: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account that looks at a profile; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the profile of [accountId], seen as the account whose key is [account]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("accountId") accountId: String,
            ): ProfileViewModel
        }

        /** Whether the profile belongs to the account that looks at it. */
        private val isSelf: Boolean = AccountKey.parse(account)?.userId == accountId

        /** Whether the screen has been on show before. */
        private var isShownBefore: Boolean = false

        /** The top of the screen as it changes. */
        private val headerState = MutableStateFlow<ProfileHeaderState>(ProfileHeaderState.Loading)

        /** The polls the account voted in during this session, by the id of the post that carries them. */
        private val pollOverrides = MutableStateFlow<Map<String, Poll>>(emptyMap())

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<ProfileEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** The optimistic interactions, created once the session is known. */
        private val interactions: Deferred<PostInteractions?> =
            viewModelScope.async { sessionLookup.await()?.let { PostInteractions(it.interactions, viewModelScope) } }

        /** The profile, loading, loaded or failed. */
        public val header: StateFlow<ProfileHeaderState> = headerState.asStateFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<ProfileEvent> = eventChannel.receiveAsFlow()

        /** The posts of the account, with the local changes applied. */
        public val posts: Flow<PagingData<Post>> =
            combine(
                sessionPager { cursor -> loadPosts(cursor) }.flow.cachedIn(viewModelScope),
                interactionOverrides(),
                pollOverrides,
            ) { data, _, polls -> data.map { post -> post.overlaid(interactions.await(), polls) } }

        init {
            reload()
            viewModelScope.launch {
                interactions.await()?.run { errors.collect { send(ProfileEvent.ShowError(it)) } }
            }
        }

        /** Loads the profile and its relationship again. */
        public fun reload() {
            headerState.value = ProfileHeaderState.Loading
            log.debug("profile requested")
            viewModelScope.launch {
                val session = sessionLookup.await()
                val state =
                    session?.loadHeader(accountId, isSelf) ?: ProfileHeaderState.Failed(SessionError.Unauthorized)
                headerState.value = state
                if (state is ProfileHeaderState.Failed) {
                    log.debug("profile failed: ${state.error}")
                } else {
                    log.debug("profile arrived")
                }
            }
        }

        /**
         * Follows the account, or unfollows it when it is followed or the follow request is pending.
         * The button is busy until the server answers; a failure keeps the old relationship.
         */
        public fun toggleFollow() {
            val loaded = header.value as? ProfileHeaderState.Loaded ?: return
            val relationship = loaded.relationship ?: return
            if (loaded.isFollowBusy) return
            headerState.value = loaded.copy(isFollowBusy = true)
            log.debug("follow change requested")
            viewModelScope.launch {
                val isFollowed = relationship.isFollowing || relationship.isRequested
                val api = sessionLookup.await()?.profiles
                val outcome = api?.setFollowing(accountId, !isFollowed) ?: Outcome.Failure(SessionError.Unauthorized)
                headerState.update { it.finishedFollow(updated = outcome.valueOrNull()) }
                if (outcome is Outcome.Failure) {
                    log.debug("follow change failed: ${outcome.error}")
                    send(ProfileEvent.ShowError(outcome.error))
                }
            }
        }

        /** Asks the screen to open the editor of the account's own profile. */
        public fun onEditProfile() {
            send(ProfileEvent.EditProfile)
        }

        /**
         * Tells the view model that its screen is on show. The first time changes nothing, as the profile
         * loaded on creation; after that the screen came back, for instance from the editor, so the
         * profile loads again.
         */
        public fun onShown() {
            log.debug("screen shown (shown before: $isShownBefore)")
            if (isShownBefore) reload()
            isShownBefore = true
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

        /** Answers a tap on a link of the bio or of a field; a mention asks the server which profile it is. */
        public fun onLinkClick(link: RichLink) {
            viewModelScope.launch { send(link.toEvent(search = sessionLookup.await()?.search, log = log)) }
        }

        /** One page of the account's posts at [cursor]; without a session the account counts as signed out. */
        private suspend fun loadPosts(cursor: Cursor?): Outcome<Page<Post>> {
            log.debug("page requested (${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                log.debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            return session.profiles.posts(accountId, cursor).also { log.debug(pageNote(it)) }
        }

        /** The locally changed posts; empty when there is no session. */
        private fun interactionOverrides(): Flow<Map<String, Post>> =
            flow {
                val current = interactions.await()
                if (current == null) emit(emptyMap()) else emitAll(current.overrides)
            }

        /** Runs [toggle] on the interactions, or tells the reader that the account is signed out. */
        private fun withInteractions(toggle: (PostInteractions) -> Unit) {
            viewModelScope.launch {
                val current = interactions.await()
                if (current == null) send(ProfileEvent.ShowError(SessionError.Unauthorized)) else toggle(current)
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
                        log.debug("vote failed: ${outcome.error}")
                        send(ProfileEvent.ShowError(outcome.error))
                    }

                    null -> {
                        send(ProfileEvent.ShowError(SessionError.Unauthorized))
                    }
                }
            }
        }

        /** Queues [event] for the screen. */
        private fun send(event: ProfileEvent) {
            eventChannel.trySend(event)
        }
    }
