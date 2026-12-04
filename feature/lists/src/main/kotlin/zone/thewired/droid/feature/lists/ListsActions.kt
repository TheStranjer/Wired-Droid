package zone.thewired.droid.feature.lists

import zone.thewired.droid.core.protocol.session.TimelineList

/** What the reader can do on the screen of their lists. */
public data class ListsActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Opens the members of a list. */
    val onOpen: (TimelineList) -> Unit,
    /** Creates a list with the typed title. */
    val onCreate: () -> Unit,
    /** Renames a list, given its id and the new title. */
    val onRename: (String, String) -> Unit,
    /** Deletes the list with the given id. */
    val onDelete: (String) -> Unit,
    /** Loads the lists again. */
    val onRetry: () -> Unit,
    /** Clears the error that is shown. */
    val onDismissError: () -> Unit,
)
