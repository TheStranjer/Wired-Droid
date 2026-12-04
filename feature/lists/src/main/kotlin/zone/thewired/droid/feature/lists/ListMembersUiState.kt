package zone.thewired.droid.feature.lists

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.SessionError

/** What the screen of one list's members shows besides the members themselves. */
public data class ListMembersUiState(
    /** Accounts the reader follows that match the search, to add. */
    val suggestions: List<Author> = emptyList(),
    /** Whether the search is waiting for the server. */
    val isSearching: Boolean = false,
    /** The ids of accounts being added or removed. */
    val pendingIds: Set<String> = emptySet(),
    /** Why the last call failed, or null when it did not. */
    val error: SessionError? = null,
)
