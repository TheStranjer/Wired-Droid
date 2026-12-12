package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED
import zone.thewired.droid.core.testing.session.FakeDefaults.label

/** An [AdminReportsApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminReportsApi : AdminReportsApi {
    /** Every call so far, e.g. `setState 1 Closed`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [reports]. */
    public var reports: suspend (AdminReportState?, Cursor?) -> Outcome<Page<AdminReport>> = { _, _ -> UNSUPPORTED }

    /** The answer to [report]. */
    public var report: suspend (String) -> Outcome<AdminReport> = { UNSUPPORTED }

    /** The answer to [setState]. */
    public var setState: suspend (String, AdminReportState) -> Outcome<AdminReport> = { _, _ -> UNSUPPORTED }

    /** The answer to [assignToSelf]. */
    public var assignToSelf: suspend (String) -> Outcome<AdminReport> = { UNSUPPORTED }

    /** The answer to [unassign]. */
    public var unassign: suspend (String) -> Outcome<AdminReport> = { UNSUPPORTED }

    /** The answer to [addNote]. */
    public var addNote: suspend (String, String) -> Outcome<AdminReport> = { _, _ -> UNSUPPORTED }

    /** The answer to [deleteNote]. */
    public var deleteNote: suspend (String, String) -> Outcome<AdminReport> = { _, _ -> UNSUPPORTED }

    override suspend fun reports(
        state: AdminReportState?,
        cursor: Cursor?,
    ): Outcome<Page<AdminReport>> {
        calls += "reports ${state?.name ?: "all"} ${label(cursor)}"
        return reports.invoke(state, cursor)
    }

    override suspend fun report(id: String): Outcome<AdminReport> {
        calls += "report $id"
        return report.invoke(id)
    }

    override suspend fun setState(
        id: String,
        state: AdminReportState,
    ): Outcome<AdminReport> {
        calls += "setState $id ${state.name}"
        return setState.invoke(id, state)
    }

    override suspend fun assignToSelf(id: String): Outcome<AdminReport> {
        calls += "assignToSelf $id"
        return assignToSelf.invoke(id)
    }

    override suspend fun unassign(id: String): Outcome<AdminReport> {
        calls += "unassign $id"
        return unassign.invoke(id)
    }

    override suspend fun addNote(
        id: String,
        content: String,
    ): Outcome<AdminReport> {
        calls += "addNote $id $content"
        return addNote.invoke(id, content)
    }

    override suspend fun deleteNote(
        reportId: String,
        noteId: String,
    ): Outcome<AdminReport> {
        calls += "deleteNote $reportId $noteId"
        return deleteNote.invoke(reportId, noteId)
    }
}
