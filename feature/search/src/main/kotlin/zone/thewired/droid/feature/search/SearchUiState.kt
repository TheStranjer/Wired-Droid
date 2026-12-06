package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SearchType
import zone.thewired.droid.core.protocol.session.SessionError

/** What the search screen shows below the field. */
public sealed interface SearchUiState {
    /** Nothing was asked yet: the query is blank or too short to search for. */
    public data object Idle : SearchUiState

    /** A search is on its way. */
    public data object Searching : SearchUiState

    /** The server answered. */
    public data class Results(
        /** What the server found, with every page loaded since. */
        val results: SearchResults,
        /** Whether the same query is being run again while these results stay on screen. */
        val isRefreshing: Boolean = false,
        /** Why the last refresh failed, or null when it did not; the results shown are the older ones. */
        val refreshError: SessionError? = null,
        /** The kinds of result that may have more to load. */
        val moreTypes: Set<SearchType> = emptySet(),
        /** The kind whose next page is on its way, or null when none is. */
        val loadingType: SearchType? = null,
        /** Why the last next-page request failed, or null. */
        val moreError: SessionError? = null,
        /**
         * The handle the query named when the server could not find that account; the results hold no account
         * with it.
         */
        val unfoundHandle: Handle? = null,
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

/** How many results of [type] this holds. */
internal fun SearchResults.count(type: SearchType): Int =
    when (type) {
        SearchType.Accounts -> accounts.size
        SearchType.Posts -> posts.size
        SearchType.Hashtags -> hashtags.size
    }

/** The kind of result this tab shows alone, or null for the tab that shows them all. */
internal fun SearchTab.type(): SearchType? =
    when (this) {
        SearchTab.All -> null
        SearchTab.Accounts -> SearchType.Accounts
        SearchTab.Hashtags -> SearchType.Hashtags
        SearchTab.Posts -> SearchType.Posts
    }
