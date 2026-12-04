package zone.thewired.droid.feature.compose

/** What the reader can do on the drafts list. */
internal data class DraftsActions(
    /** Opens the composer on the draft kept under the given context. */
    val onResume: (String) -> Unit,
    /** Asks to delete the draft kept under the given context. */
    val onAskDelete: (String) -> Unit,
    /** Deletes the draft the reader asked to delete. */
    val onConfirmDelete: () -> Unit,
    /** Keeps it. */
    val onCancelDelete: () -> Unit,
    /** Leaves the list. */
    val onBack: () -> Unit,
)
