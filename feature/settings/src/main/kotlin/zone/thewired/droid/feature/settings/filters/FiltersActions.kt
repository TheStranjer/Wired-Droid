package zone.thewired.droid.feature.settings.filters

/** What the filter list reports back. */
public data class FiltersActions(
    /** Goes back to settings. */
    val onBack: () -> Unit,
    /** Opens the editor for a new filter. */
    val onAdd: () -> Unit,
    /** Opens the editor for the filter with this id. */
    val onEdit: (String) -> Unit,
    /** Deletes the filter with this id, once the reader confirmed. */
    val onDelete: (String) -> Unit,
    /** Loads the filters again after a failure. */
    val onRetry: () -> Unit,
    /** Clears the error. */
    val onDismissError: () -> Unit,
)
