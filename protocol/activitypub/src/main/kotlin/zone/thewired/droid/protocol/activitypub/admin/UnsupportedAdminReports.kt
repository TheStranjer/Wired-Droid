package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The reports of a server family that has no admin reports API: every call is unsupported. */
internal object UnsupportedAdminReports : AdminReportsApi {
    override suspend fun reports(
        state: AdminReportState?,
        cursor: Cursor?,
    ): Outcome<Page<AdminReport>> = UNSUPPORTED

    override suspend fun report(id: String): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun setState(
        id: String,
        state: AdminReportState,
    ): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun assignToSelf(id: String): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun unassign(id: String): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun addNote(
        id: String,
        content: String,
    ): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun deleteNote(
        reportId: String,
        noteId: String,
    ): Outcome<AdminReport> = UNSUPPORTED
}
