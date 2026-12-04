package zone.thewired.droid.feature.lists

import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineList

/** What the screen of the reader's lists shows. */
public data class ListsUiState(
    /** Whether the lists are still being loaded. */
    val isLoading: Boolean = true,
    /** The reader's lists, in the server's order. */
    val lists: List<TimelineList> = emptyList(),
    /** Whether a create, rename or delete is waiting for the server. */
    val isWorking: Boolean = false,
    /** Why the last call failed, or null when it did not. */
    val error: SessionError? = null,
)
