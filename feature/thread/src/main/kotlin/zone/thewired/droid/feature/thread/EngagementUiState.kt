package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.protocol.session.SessionError

/** What a list of a post's engagements shows. */
public sealed interface EngagementUiState {
    /** The first accounts are being fetched. */
    public data object Loading : EngagementUiState

    /** Accounts arrived. */
    public data class Loaded(
        /** The accounts: one group per emoji for reactions, otherwise a single group. */
        val groups: List<EngagementGroup>,
        /** Whether the server has another page of accounts. */
        val hasMore: Boolean,
        /** Whether the next page is being fetched. */
        val isLoadingMore: Boolean = false,
        /** Why the last attempt at the next page failed, or null when it did not. */
        val moreError: SessionError? = null,
        /** Whether a newer copy of the accounts is being fetched while these stay on screen. */
        val isRefreshing: Boolean = false,
        /** Why the last refresh failed, or null when it did not; the accounts shown are the older copy. */
        val refreshError: SessionError? = null,
    ) : EngagementUiState

    /** The accounts could not be fetched. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : EngagementUiState
}
