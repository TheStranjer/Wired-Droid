package zone.thewired.droid.protocol.activitypub.admin.wired

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.admin.VERIFY_CREDENTIALS_PATH
import zone.thewired.droid.protocol.activitypub.admin.andThen
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Where reports are assigned. */
private const val ASSIGN_PATH = "$PLEROMA_ADMIN_ROOT/reports/assign_account"

/** The signed-in account's name, as `verify_credentials` gives it. */
@Serializable
internal data class OwnNicknameEntity(
    /** The local account's name. */
    val username: String,
)

/**
 * Wired's reports: the Pleroma dialect's ([dialect]), which can also be assigned to a moderator through [api].
 */
internal class WiredAdminReports(
    /** The Pleroma-dialect reports underneath. */
    private val dialect: AdminReportsApi,
    /** Calls the server. */
    private val api: ApiClient,
) : AdminReportsApi {
    override suspend fun reports(
        state: AdminReportState?,
        cursor: Cursor?,
    ): Outcome<Page<AdminReport>> =
        dialect
            .reports(state = state, cursor = cursor)
            .map { page -> page.copy(items = page.items.map { it.assignable() }) }

    override suspend fun report(id: String): Outcome<AdminReport> = dialect.report(id).map { it.assignable() }

    override suspend fun setState(
        id: String,
        state: AdminReportState,
    ): Outcome<AdminReport> = dialect.setState(id = id, state = state).map { it.assignable() }

    override suspend fun assignToSelf(id: String): Outcome<AdminReport> =
        when (val own = api.get<OwnNicknameEntity>(path = VERIFY_CREDENTIALS_PATH)) {
            is Outcome.Success -> assign(id = id, nickname = JsonPrimitive(own.value.body.username))
            is Outcome.Failure -> own
        }

    override suspend fun unassign(id: String): Outcome<AdminReport> = assign(id = id, nickname = JsonNull)

    override suspend fun addNote(
        id: String,
        content: String,
    ): Outcome<AdminReport> = dialect.addNote(id = id, content = content).map { it.assignable() }

    override suspend fun deleteNote(
        reportId: String,
        noteId: String,
    ): Outcome<AdminReport> = dialect.deleteNote(reportId = reportId, noteId = noteId).map { it.assignable() }

    /** Assigns the report [id] to [nickname], or to nobody when it is JSON null, then reads it again. */
    private suspend fun assign(
        id: String,
        nickname: JsonElement,
    ): Outcome<AdminReport> =
        api
            .postJson<Unit>(path = ASSIGN_PATH, body = assignment(id = id, nickname = nickname))
            .andThen { report(id) }
}

/** The request body that assigns the report [id] to [nickname]: `{"reports":[{"id":…,"assigned_account":…}]}`. */
private fun assignment(
    id: String,
    nickname: JsonElement,
): JsonObject {
    val entry = JsonObject(mapOf("id" to JsonPrimitive(id), "assigned_account" to nickname))
    return JsonObject(mapOf("reports" to JsonArray(listOf(entry))))
}

/** This report, marked as one a moderator can be assigned. */
private fun AdminReport.assignable(): AdminReport = copy(isAssignable = true)
