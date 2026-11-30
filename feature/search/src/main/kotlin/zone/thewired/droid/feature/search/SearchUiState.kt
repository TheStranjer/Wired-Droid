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
    ) : SearchUiState

    /** The search failed. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : SearchUiState
}

/** Whether the search found no accounts, no hashtags and no posts. */
internal fun SearchResults.isNothing(): Boolean = accounts.isEmpty() && hashtags.isEmpty() && posts.isEmpty()
