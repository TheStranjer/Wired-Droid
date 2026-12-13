package zone.thewired.droid.feature.admin.announcements

/** What the announcements screen can ask for. */
public data class AnnouncementsActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Opens the editor for a new announcement (null) or for the one with this id. */
    val onEdit: (String?) -> Unit,
    /** Deletes the announcement with this id. */
    val onDelete: (String) -> Unit,
    /** Forgets the error. */
    val onDismissError: () -> Unit,
)
