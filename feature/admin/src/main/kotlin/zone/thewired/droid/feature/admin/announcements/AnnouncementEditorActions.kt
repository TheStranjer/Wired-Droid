package zone.thewired.droid.feature.admin.announcements

/** What the announcement editor can ask for. */
public data class AnnouncementEditorActions(
    /** Leaves without saving. */
    val onBack: () -> Unit,
    /** Loads the announcement again. */
    val onRetry: () -> Unit,
    /** Sets the all-day switch. */
    val onSetAllDay: (Boolean) -> Unit,
    /** Saves. */
    val onSave: () -> Unit,
    /** Forgets the problem and error. */
    val onDismissError: () -> Unit,
)
