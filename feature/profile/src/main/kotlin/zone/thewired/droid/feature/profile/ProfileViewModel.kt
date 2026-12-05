package zone.thewired.droid.feature.profile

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostFeed
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import zone.thewired.droid.core.ui.post.toNavigationEvent
import zone.thewired.droid.core.ui.richtext.RichLink

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ProfileViewModel"

/** Writes one step of this view model to the log. */
internal fun LogSink.debug(message: String) {
    log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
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

/** Cancels the header fetch this job runs, if it is still on its way, because a newer one starts. */
internal fun Job?.cancelOlderFetch(log: LogSink) {
    if (this?.isActive == true) log.debug("older profile fetch cancelled")
    this?.cancel()
}

/**
 * Holds the profile of one account as another account sees it: the profile and its relationship, the
 * account's posts, and the local changes laid over them (optimistic favourites, boosts, bookmarks and
 * reactions, and voted polls), which every screen of the account shares. It is built with the
 * `storageKey` of the account that looks and the id of the account that is looked at.
 */
@HiltViewModel(assistedFactory = ProfileViewModel.Factory::class)
public class ProfileViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("accountId") private val accountId: String,
        sessions: SessionProvider,
        store: PostStore,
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

        /** The key of the account that looks, or null when [account] does not parse. */
        private val accountKey: AccountKey? = AccountKey.parse(account)

        /** Whether the profile belongs to the account that looks at it. */
        private val isSelf: Boolean = accountKey?.userId == accountId

        /** Whether the screen went away for another screen (not for a rotation) and has not come back yet. */
        private var isAwayForAnotherScreen: Boolean = false

        /** The header fetch on its way, cancelled when a newer one starts. */
        private var headerJob: Job? = null

        /** A follow result that arrived while the header was not loaded, laid over the next loaded header. */
        private var pendingFollow: Relationship? = null

        /** The top of the screen as it changes. */
        private val headerState = MutableStateFlow<ProfileHeaderState>(ProfileHeaderState.Loading)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<PostNavigationEvent>(Channel.BUFFERED)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** What the reader's taps on the account's posts do. */
        private val feed =
            PostFeed(
                account = accountKey,
                store = store,
                session = { sessionLookup.await() },
                scope = viewModelScope,
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /** The profile, loading, loaded or failed. */
        public val header: StateFlow<ProfileHeaderState> = headerState.asStateFlow()

        /** What the screen should do once, such as opening a thread; each event arrives once. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        /** Which of the account's posts the list shows. */
        private val filterState = MutableStateFlow(AccountPostsFilter.Posts)

        /** Which of the account's posts the list shows; it starts at posts without replies. */
        public val filter: StateFlow<AccountPostsFilter> = filterState.asStateFlow()

        /**
         * The posts of the account that [filter] lets through, with the local changes applied and the deleted
         * ones left out.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val posts: Flow<PagingData<Post>> =
            combine(
                flow =
                    filterState
                        .flatMapLatest { filter -> sessionPager { cursor -> loadPosts(cursor, filter) }.flow }
                        .cachedIn(viewModelScope),
                flow2 = feed.overrides,
                flow3 = feed.deleted,
            ) { data, _, deleted -> data.filter { it.id !in deleted }.map(feed::overlay) }

        init {
            reload()
        }

        /** Loads the profile and its relationship again. */
        public fun reload() {
            headerState.value = ProfileHeaderState.Loading
            log.debug("profile requested")
            headerJob.cancelOlderFetch(log)
            headerJob =
                viewModelScope.launch {
                    val state = sessionLookup.fetchHeader(accountId, isSelf)
                    headerState.value = state.withPendingFollow()
                    if (state is ProfileHeaderState.Failed) {
                        log.debug("profile failed: ${state.error}")
                    } else {
                        log.debug("profile arrived")
                    }
                }
        }

        /**
         * Fetches the profile again while the shown one stays; a failure keeps it and tells the reader. A
         * profile that is not loaded is loaded again from scratch, as [reload] does.
         */
        public fun refresh() {
            when (val shown = header.value) {
                is ProfileHeaderState.Loaded -> if (!shown.isRefreshing && !shown.isFollowBusy) refreshShown(shown)
                is ProfileHeaderState.Failed -> reload()
                ProfileHeaderState.Loading -> log.debug("profile refresh skipped: still loading")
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
                val updated = outcome.valueOrNull()
                headerState.update { it.finishedFollow(updated = updated) }
                if (updated != null && headerState.value !is ProfileHeaderState.Loaded) {
                    pendingFollow = updated
                    log.debug("follow result kept until the profile loads")
                }
                if (outcome is Outcome.Failure) {
                    log.debug("follow change failed: ${outcome.error}")
                    eventChannel.trySend(PostNavigationEvent.ShowError(outcome.error))
                }
            }
        }

        /**
         * Tells the view model that its screen left the composition; [isChangingConfigurations] says it is only
         * being recreated, as on a rotation, and will be back with the same view model at once.
         */
        public fun onHidden(isChangingConfigurations: Boolean) {
            isAwayForAnotherScreen = !isChangingConfigurations
            log.debug("screen hidden (configuration change: $isChangingConfigurations)")
        }

        /**
         * Tells the view model that its screen is on show; back from another screen (the editor), it loads the
         * profile again.
         */
        public fun onShown() {
            log.debug("screen shown (back from another screen: $isAwayForAnotherScreen)")
            if (isAwayForAnotherScreen) reload()
            isAwayForAnotherScreen = false
        }

        /** Shows the account's posts that [filter] lets through, from the newest. */
        public fun selectFilter(filter: AccountPostsFilter) {
            if (filterState.value == filter) return
            log.debug("filter picked (${filter.name.lowercase()})")
            filterState.value = filter
        }

        /** Does what [action] asks on [post]. */
        public fun onPostAction(
            post: Post,
            action: PostAction,
        ) {
            feed.onPostAction(post = post, action = action)
        }

        /** Answers a tap on a link of the bio or of a field; a mention asks the server which profile it is. */
        public fun onLinkClick(link: RichLink) {
            viewModelScope.launch {
                eventChannel.trySend(link.toNavigationEvent(search = sessionLookup.await()?.search, log = log))
            }
        }

        /** Fetches a newer copy of [shown], which stays on screen until it arrives. */
        private fun refreshShown(shown: ProfileHeaderState.Loaded) {
            headerState.value = shown.copy(isRefreshing = true)
            log.debug("profile refresh requested")
            headerJob.cancelOlderFetch(log)
            headerJob =
                viewModelScope.launch {
                    val state = sessionLookup.fetchHeader(accountId, isSelf)
                    if (state is ProfileHeaderState.Failed) {
                        // Only the flag changes, so a follow made while the refresh ran is not undone.
                        headerState.update { it.finishedRefresh() }
                        log.debug("profile refresh failed: ${state.error}")
                        eventChannel.trySend(PostNavigationEvent.ShowError(state.error))
                    } else {
                        headerState.value = state.withPendingFollow()
                        log.debug("profile arrived")
                    }
                }
        }

        /** This header with a follow result that came in while it loaded, which is newer than what the server sent. */
        private fun ProfileHeaderState.withPendingFollow(): ProfileHeaderState {
            val follow = pendingFollow
            return if (this is ProfileHeaderState.Loaded && follow != null) {
                pendingFollow = null
                copy(relationship = follow, isFollowBusy = false)
            } else {
                this
            }
        }

        /**
         * One page of the account's posts that [filter] lets through, at [cursor]; without a session the
         * account counts as signed out.
         */
        private suspend fun loadPosts(
            cursor: Cursor?,
            filter: AccountPostsFilter,
        ): Outcome<Page<Post>> {
            log.debug("page requested (${filter.name.lowercase()}, ${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                log.debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            val outcome = session.profiles.posts(accountId, cursor, filter = filter).also { log.debug(pageNote(it)) }
            if (outcome is Outcome.Success) feed.reconcile(outcome.value.items)
            return outcome
        }
    }
