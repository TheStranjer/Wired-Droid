package zone.thewired.droid.feature.thread

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "EngagementViewModel"

/**
 * Writes one step of the engagement view model to the log. Internal because the view model calls it
 * from outside this file's facade class, where a private function would need a synthetic accessor.
 */
internal fun LogSink.debug(message: String) {
    log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
}

/**
 * Holds the accounts behind one kind of engagement with one post: who favourited, boosted or quoted
 * it, page by page, or who reacted to it, grouped by emoji. It is built with the account's
 * `storageKey`, the id of the post and the kind, loads the accounts when it is created and fetches them
 * again when asked to refresh.
 */
@HiltViewModel(assistedFactory = EngagementViewModel.Factory::class)
public class EngagementViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("postId") private val postId: String,
        @Assisted private val kind: EngagementKind,
        sessions: SessionProvider,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account, a post and a kind; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the [kind] engagements of [postId], read as the account whose key is [account]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("postId") postId: String,
                kind: EngagementKind,
            ): EngagementViewModel
        }

        /** The state as it changes. */
        private val current = MutableStateFlow<EngagementUiState>(EngagementUiState.Loading)

        /** Where the next page starts, or null when there is none. */
        private val nextCursor = MutableStateFlow<Cursor?>(null)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** What the screen shows: loading, the accounts, or why they could not be fetched. */
        public val state: StateFlow<EngagementUiState> = current.asStateFlow()

        init {
            load()
        }

        /** Fetches the accounts again from the start, unless they are being fetched right now. */
        public fun retry() {
            if (current.value !is EngagementUiState.Loading) load()
        }

        /**
         * Fetches the accounts again from the first page while the shown ones stay; a failure keeps them and
         * says why.
         */
        public fun refresh() {
            when (val shown = current.value) {
                is EngagementUiState.Loaded -> if (!shown.isRefreshing && !shown.isLoadingMore) refreshShown(shown)
                is EngagementUiState.Failed -> load()
                EngagementUiState.Loading -> Unit
            }
        }

        /** Fetches the next page, if there is one and neither it nor a refresh is already on its way. */
        public fun loadMore() {
            val shown = current.value as? EngagementUiState.Loaded ?: return
            if (!shown.hasMore || shown.isLoadingMore || shown.isRefreshing) return
            val loading = shown.copy(isLoadingMore = true, moreError = null)
            current.value = loading
            log.debug("more requested")
            viewModelScope.launch {
                val outcome =
                    sessionLookup.await()?.page(nextCursor.value) ?: Outcome.Failure(SessionError.Unauthorized)
                current.value =
                    when (outcome) {
                        is Outcome.Success -> {
                            append(shown = loading, page = outcome.value)
                        }

                        is Outcome.Failure -> {
                            log.debug("more failed: ${outcome.error}")
                            loading.copy(isLoadingMore = false, moreError = outcome.error)
                        }
                    }
            }
        }

        /** Shows the loading state and fetches the accounts. */
        private fun load() {
            current.value = EngagementUiState.Loading
            log.debug("load requested (${kind.name.lowercase()})")
            viewModelScope.launch {
                current.value =
                    when (val outcome = firstFetch()) {
                        is Outcome.Success -> {
                            outcome.value
                        }

                        is Outcome.Failure -> {
                            log.debug("load failed: ${outcome.error}")
                            EngagementUiState.Failed(outcome.error)
                        }
                    }
            }
        }

        /** Fetches a newer copy of the accounts while [shown] stays on screen. */
        private fun refreshShown(shown: EngagementUiState.Loaded) {
            current.value = shown.copy(isRefreshing = true, refreshError = null)
            log.debug("refresh requested (${kind.name.lowercase()})")
            viewModelScope.launch {
                current.value =
                    when (val outcome = firstFetch()) {
                        is Outcome.Success -> {
                            outcome.value
                        }

                        is Outcome.Failure -> {
                            log.debug("refresh failed: ${outcome.error}")
                            shown.copy(isRefreshing = false, refreshError = outcome.error)
                        }
                    }
            }
        }

        /** The accounts from the start of the list; without a session the account counts as signed out. */
        private suspend fun firstFetch(): Outcome<EngagementUiState.Loaded> {
            val session = sessionLookup.await()
            if (session == null) log.debug("no session for the account")
            return when {
                session == null -> Outcome.Failure(SessionError.Unauthorized)
                kind == EngagementKind.Reactions -> session.reactions()
                else -> session.firstPage()
            }
        }

        /** Every reaction on the post, one group per emoji; the list is not paged. */
        private suspend fun AccountSession.reactions(): Outcome<EngagementUiState.Loaded> =
            interactions.reactionAccounts(postId).map { reactions ->
                log.debug("reactions arrived: ${reactions.size} emoji")
                val groups = reactions.map { EngagementGroup(reaction = it.reaction, accounts = it.accounts) }
                EngagementUiState.Loaded(groups = groups, hasMore = false)
            }

        /** The first page of a paged list, as a single group. */
        private suspend fun AccountSession.firstPage(): Outcome<EngagementUiState.Loaded> =
            page(cursor = null).map { page ->
                keepCursor(page)
                EngagementUiState.Loaded(
                    groups = listOf(EngagementGroup(reaction = null, accounts = page.items)),
                    hasMore = page.next != null,
                )
            }

        /**
         * The page of the paged list of [kind] that starts at [cursor]. Reactions are not paged and never
         * get here; they share the last branch only to keep the `when` exhaustive.
         */
        private suspend fun AccountSession.page(cursor: Cursor?): Outcome<Page<Author>> =
            when (kind) {
                EngagementKind.Favourites -> {
                    interactions.favouritedBy(postId = postId, cursor = cursor)
                }

                EngagementKind.Boosts -> {
                    interactions.boostedBy(postId = postId, cursor = cursor)
                }

                EngagementKind.Quotes, EngagementKind.Reactions -> {
                    interactions.quotedBy(
                        postId = postId,
                        cursor = cursor,
                    )
                }
            }

        /** [shown] with the accounts of [page] that it does not have yet added to its single group. */
        private fun append(
            shown: EngagementUiState.Loaded,
            page: Page<Author>,
        ): EngagementUiState.Loaded {
            keepCursor(page)
            val group = shown.groups.single()
            val accounts = (group.accounts + page.items).distinctBy { it.id }
            return shown.copy(
                groups = listOf(group.copy(accounts = accounts)),
                hasMore = page.next != null,
                isLoadingMore = false,
            )
        }

        /** Keeps where the page after [page] starts and logs that [page] arrived. */
        private fun keepCursor(page: Page<Author>) {
            nextCursor.value = page.next
            val cursor = if (page.next == null) "absent" else "present"
            log.debug("page arrived: ${page.items.size} accounts, next cursor $cursor")
        }
    }
