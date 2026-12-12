package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** Reports filed on the server, for moderators. */
public interface AdminReportsApi {
    /** One page of reports in [state] (every state when null), newest first, starting at [cursor]. */
    public suspend fun reports(
        state: AdminReportState?,
        cursor: Cursor?,
    ): Outcome<Page<AdminReport>>

    /** The report [id]. */
    public suspend fun report(id: String): Outcome<AdminReport>

    /** Moves the report [id] to [state] and answers it as it now is. */
    public suspend fun setState(
        id: String,
        state: AdminReportState,
    ): Outcome<AdminReport>

    /** Makes the signed-in moderator the report's assignee. */
    public suspend fun assignToSelf(id: String): Outcome<AdminReport>

    /** Takes the report's assignee away. */
    public suspend fun unassign(id: String): Outcome<AdminReport>

    /** Adds a note saying [content] to the report [id]. */
    public suspend fun addNote(
        id: String,
        content: String,
    ): Outcome<AdminReport>

    /** Deletes the note [noteId] of the report [reportId]. */
    public suspend fun deleteNote(
        reportId: String,
        noteId: String,
    ): Outcome<AdminReport>
}
