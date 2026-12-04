package zone.thewired.droid.feature.lists

import zone.thewired.droid.core.model.Author

/** What the reader can do on the screen of one list's members. */
public data class ListMembersActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Searches the followed accounts for the typed query. */
    val onSearch: () -> Unit,
    /** Adds an account to the list. */
    val onAdd: (Author) -> Unit,
    /** Removes the member with the given account id. */
    val onRemove: (String) -> Unit,
    /** Opens the profile of the account with the given id. */
    val onOpenProfile: (String) -> Unit,
    /** Clears the error that is shown. */
    val onDismissError: () -> Unit,
)
