package zone.thewired.droid.feature.admin.reports

import zone.thewired.droid.core.protocol.admin.AdminReportState

/** What the report screen can ask for. */
public data class ReportActions(
    /** Leaves the report. */
    val onBack: () -> Unit,
    /** Loads the report again. */
    val onRetry: () -> Unit,
    /** Moves the report to this state: resolve, close or reopen. */
    val onSetState: (AdminReportState) -> Unit,
    /** Makes the signed-in moderator the report's assignee. */
    val onAssignToSelf: () -> Unit,
    /** Takes the report's assignee away. */
    val onUnassign: () -> Unit,
    /** Adds the note being written. */
    val onAddNote: () -> Unit,
    /** Deletes the note with this id. */
    val onDeleteNote: (String) -> Unit,
    /** Forgets the last error. */
    val onDismissError: () -> Unit,
    /** Opens the admin page of an account by its id, or null when the app has none yet. */
    val onOpenUser: ((String) -> Unit)? = null,
)
