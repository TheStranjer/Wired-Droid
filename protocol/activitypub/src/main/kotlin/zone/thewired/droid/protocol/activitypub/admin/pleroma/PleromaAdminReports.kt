package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.admin.andThen
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The path of the reports. */
private const val REPORTS_PATH = "$PLEROMA_ADMIN_ROOT/reports"

/** How many reports one page asks for. */
private const val PAGE_SIZE = 20

/** The number of the newest page. */
private const val FIRST_PAGE = 1

/** The query parameter, also in cursors, that names a page. */
private const val PAGE_PARAMETER = "page"

/** The reports of the Pleroma dialect, read through [api]; [localHost] completes local handles. */
internal class PleromaAdminReports(
    /** Calls the server. */
    private val api: ApiClient,
    /** The host of the server's own accounts, for handles. */
    private val localHost: String,
) : AdminReportsApi {
    override suspend fun reports(
        state: AdminReportState?,
        cursor: Cursor?,
    ): Outcome<Page<AdminReport>> {
        val paging = mapOf(PAGE_PARAMETER to FIRST_PAGE.toString(), "page_size" to PAGE_SIZE.toString())
        val filter = state?.let { mapOf("state" to it.pleromaName()) }.orEmpty()
        val query = (paging + filter).withCursor(cursor)
        val number = query[PAGE_PARAMETER]?.toIntOrNull() ?: FIRST_PAGE
        return api
            .get<PleromaReportPageEntity>(path = REPORTS_PATH, query = query)
            .map { it.body.toPage(number = number, localHost = localHost) }
    }

    override suspend fun report(id: String): Outcome<AdminReport> =
        api.get<PleromaReportEntity>(path = "$REPORTS_PATH/$id").map { it.body.toAdminReport(localHost) }

    override suspend fun setState(
        id: String,
        state: AdminReportState,
    ): Outcome<AdminReport> =
        api
            .patchJson<Unit>(path = REPORTS_PATH, body = stateChange(id = id, state = state))
            .andThen { report(id) }

    override suspend fun assignToSelf(id: String): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun unassign(id: String): Outcome<AdminReport> = UNSUPPORTED

    override suspend fun addNote(
        id: String,
        content: String,
    ): Outcome<AdminReport> =
        api
            .postJson<Unit>(path = "$REPORTS_PATH/$id/notes", body = noteBody(content))
            .andThen { report(id) }

    override suspend fun deleteNote(
        reportId: String,
        noteId: String,
    ): Outcome<AdminReport> =
        api
            .delete<Unit>(path = "$REPORTS_PATH/$reportId/notes/$noteId")
            .andThen { report(reportId) }
}

/** This answer, page [number], as a page of reports; there is a next one while the total goes past it. */
private fun PleromaReportPageEntity.toPage(
    number: Int,
    localHost: String,
): Page<AdminReport> =
    Page(
        items = reports.map { it.toAdminReport(localHost) },
        next = Cursor(value = "$PAGE_PARAMETER=${number + 1}").takeIf { number.toLong() * PAGE_SIZE < total },
        previous = null,
    )

/** The body that moves the report [id] to [state]. */
private fun stateChange(
    id: String,
    state: AdminReportState,
): JsonObject {
    val change = JsonObject(mapOf("id" to JsonPrimitive(id), "state" to JsonPrimitive(state.pleromaName())))
    return JsonObject(mapOf("reports" to JsonArray(listOf(change))))
}

/** The body that adds a note saying [content]. */
private fun noteBody(content: String): JsonObject = buildJsonObject { put(key = "content", value = content) }
