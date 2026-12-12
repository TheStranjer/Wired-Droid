package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The session's admin reports: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminReports(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminReportsApi {
    override suspend fun reports(
        state: AdminReportState?,
        cursor: Cursor?,
    ): Outcome<Page<AdminReport>> = families.call { it.reports.reports(state = state, cursor = cursor) }

    override suspend fun report(id: String): Outcome<AdminReport> = families.call { it.reports.report(id) }

    override suspend fun setState(
        id: String,
        state: AdminReportState,
    ): Outcome<AdminReport> = families.call { it.reports.setState(id = id, state = state) }

    override suspend fun assignToSelf(id: String): Outcome<AdminReport> = families.call { it.reports.assignToSelf(id) }

    override suspend fun unassign(id: String): Outcome<AdminReport> = families.call { it.reports.unassign(id) }

    override suspend fun addNote(
        id: String,
        content: String,
    ): Outcome<AdminReport> = families.call { it.reports.addNote(id = id, content = content) }

    override suspend fun deleteNote(
        reportId: String,
        noteId: String,
    ): Outcome<AdminReport> = families.call { it.reports.deleteNote(reportId = reportId, noteId = noteId) }
}
