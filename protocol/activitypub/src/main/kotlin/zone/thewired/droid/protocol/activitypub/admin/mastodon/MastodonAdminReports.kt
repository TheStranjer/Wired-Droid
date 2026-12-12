package zone.thewired.droid.protocol.activitypub.admin.mastodon

import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.MASTODON_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.pageQuery
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The path of the reports. */
private const val REPORTS_PATH = "$MASTODON_ADMIN_ROOT/reports"

/** Mastodon's reports, read through [api]; [localHost] completes local handles. */
internal class MastodonAdminReports(
    /** Calls the server. */
    private val api: ApiClient,
    /** The host of the server's own accounts, for handles. */
    private val localHost: String,
) : AdminReportsApi {
    override suspend fun reports(
        state: AdminReportState?,
        cursor: Cursor?,
    ): Outcome<Page<AdminReport>> =
        api
            .get<List<MastodonReportEntity>>(path = REPORTS_PATH, query = state.resolvedQuery() + pageQuery(cursor))
            .map { response ->
                Page(
                    items = response.body.map { it.toAdminReport(localHost) },
                    next = response.next,
                    previous = response.previous,
                )
            }

    override suspend fun report(id: String): Outcome<AdminReport> =
        api.get<MastodonReportEntity>(path = "$REPORTS_PATH/$id").map { it.body.toAdminReport(localHost) }

    override suspend fun setState(
        id: String,
        state: AdminReportState,
    ): Outcome<AdminReport> = act("$REPORTS_PATH/$id/${state.action()}")

    override suspend fun assignToSelf(id: String): Outcome<AdminReport> = act("$REPORTS_PATH/$id/assign_to_self")

    override suspend fun unassign(id: String): Outcome<AdminReport> = act("$REPORTS_PATH/$id/unassign")

    override suspend fun addNote(
        id: String,
        content: String,
    ): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun deleteNote(
        reportId: String,
        noteId: String,
    ): Outcome<AdminReport> = UNSUPPORTED

    /** Posts to [path], which changes a report, and reads the report the server answers with. */
    private suspend fun act(path: String): Outcome<AdminReport> =
        api.post<MastodonReportEntity>(path = path).map { it.body.toAdminReport(localHost) }
}

/** Mastodon's `resolved` filter for this state: open reports are unresolved; resolved and closed ones resolved. */
private fun AdminReportState?.resolvedQuery(): Map<String, String> =
    when (this) {
        null -> emptyMap()
        AdminReportState.Open -> mapOf("resolved" to "false")
        AdminReportState.Resolved, AdminReportState.Closed -> mapOf("resolved" to "true")
    }

/** The action that moves a report to this state; Mastodon cannot close without action, so closing resolves. */
private fun AdminReportState.action(): String =
    when (this) {
        AdminReportState.Open -> "reopen"
        AdminReportState.Resolved, AdminReportState.Closed -> "resolve"
    }
