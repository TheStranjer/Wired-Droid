package zone.thewired.droid.feature.profile

/** What the form's buttons do. */
internal data class EditProfileActions(
    /** Adds an empty field row. */
    val onAddField: () -> Unit,
    /** Removes the field row at the given index. */
    val onRemoveField: (index: Int) -> Unit,
    /** Saves the edit. */
    val onSave: () -> Unit,
    /** Leaves the form without saving. */
    val onCancel: () -> Unit,
)
