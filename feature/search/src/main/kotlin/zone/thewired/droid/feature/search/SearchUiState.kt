package zone.thewired.droid.feature.search

import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SessionError

/** What the search screen shows below the field. */
public sealed interface SearchUiState {
    /** Nothing was asked yet: the query is blank or too short to search for. */
    public data object Idle : SearchUiState

    /** A search is on its way. */
    public data object Searching : SearchUiState

    /** The server answered. */
    public data class Results(
        /** What the server found. */
        val results: SearchResults,
        /** Whether the same query is being run again while these results stay on screen. */
        val isRefreshing: Boolean = false,
        /** Why the last refresh failed, or null when it did not; the results shown are the older ones. */
        val refreshError: SessionError? = null,
    ) : SearchUiState

    /** The search failed. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : SearchUiState
}

/** Whether nothing the search found shows under [tab]. */
internal fun SearchResults.isNothing(tab: SearchTab): Boolean =
    when (tab) {
        SearchTab.All -> accounts.isEmpty() && hashtags.isEmpty() && posts.isEmpty()
        SearchTab.Accounts -> accounts.isEmpty()
        SearchTab.Hashtags -> hashtags.isEmpty()
        SearchTab.Posts -> posts.isEmpty()
    }
