package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.JsonObject
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.admin.andThen
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.decodeBody
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The path of the accounts. */
internal const val USERS_PATH = "$PLEROMA_ADMIN_ROOT/users"

/** How many accounts one page asks for. */
private const val PAGE_SIZE = 20

/** The number of the first page. */
private const val FIRST_PAGE = 1

/** The query parameter, also in cursors, that names a page. */
private const val PAGE_PARAMETER = "page"

/** The accounts of the Pleroma dialect, read and changed through [api]; [localHost] completes local handles. */
internal class PleromaAdminUsers(
    /** Calls the server. */
    private val api: ApiClient,
    /** The host of the server's own accounts, for handles. */
    private val localHost: String,
) : AdminUsersApi {
    override suspend fun users(
        query: AdminUserQuery,
        cursor: Cursor?,
    ): Outcome<Page<AdminUser>> {
        val parameters = query.parameters().withCursor(cursor)
        val number = parameters[PAGE_PARAMETER]?.toIntOrNull() ?: FIRST_PAGE
        return api
            .get<PleromaAdminUserPageEntity>(path = USERS_PATH, query = parameters)
            .map { it.body.toPage(number = number, localHost = localHost) }
    }

    override suspend fun user(id: String): Outcome<AdminUserDetail> =
        api
            .get<PleromaAdminAccountEntity>(path = "$USERS_PATH/$id")
            .map { pleromaDetail(it.body.toAdminUser(localHost)) }

    override suspend fun perform(
        user: AdminUser,
        action: AdminUserAction,
    ): Outcome<AdminUserDetail?> {
        val call = PLEROMA_USER_CALLS[action] ?: return UNSUPPORTED
        val sent = send(method = call.method, path = "$USERS_PATH${call.path}", body = call.body(user.nickname))
        return if (action == AdminUserAction.Delete) sent.map { null } else sent.andThen { user(user.id) }
    }

    override suspend fun setPolicy(
        user: AdminUser,
        policy: AdminPolicy,
        isOn: Boolean,
    ): Outcome<AdminUserDetail> {
        val tag = PLEROMA_POLICY_TAGS.getValue(policy)
        val body = JsonObject(mapOf("nicknames" to jsonListOf(user.nickname), "tags" to jsonListOf(tag)))
        val method = if (isOn) HttpMethod.Put else HttpMethod.Delete
        return send(method = method, path = "$USERS_PATH/tag", body = body).andThen { user(user.id) }
    }

    /** Sends [body] as JSON to [path] with [method], ignoring the answer's body. */
    private suspend fun send(
        method: HttpMethod,
        path: String,
        body: JsonObject,
    ): Outcome<Response<Unit>> =
        api.execute(method = method, path = path, decode = { decodeBody<Unit>(it) }) {
            setBody(TextContent(text = body.toString(), contentType = ContentType.Application.Json))
        }
}

/** The query parameters that ask for the first page of what this query lists. */
private fun AdminUserQuery.parameters(): Map<String, String> {
    val paging = mapOf(PAGE_PARAMETER to FIRST_PAGE.toString(), "page_size" to PAGE_SIZE.toString())
    val search =
        text
            .trim()
            .takeIf { it.isNotEmpty() }
            ?.let { mapOf("query" to it) }
            .orEmpty()
    val filters = pleromaFilters().takeIf { it.isNotEmpty() }?.joinToString(separator = ",")
    return paging + search + filters?.let { mapOf("filters" to it) }.orEmpty()
}

/** Pleroma's `filters` for this query; they combine with AND on the server. */
internal fun AdminUserQuery.pleromaFilters(): List<String> = listOfNotNull(originFilter(), statusFilter(), roleFilter())

/** The filter for where the accounts are, or null for anywhere. */
private fun AdminUserQuery.originFilter(): String? =
    when (origin) {
        AdminUserOrigin.Any -> null
        AdminUserOrigin.Local -> "local"
        AdminUserOrigin.Remote -> "external"
    }

/** The filter for the accounts' state, or null for any. */
private fun AdminUserQuery.statusFilter(): String? =
    when (status) {
        AdminUserStatus.Any -> null
        AdminUserStatus.Active -> "active"
        AdminUserStatus.Pending -> "need_approval"
        AdminUserStatus.Deactivated -> "deactivated"
    }

/** The filter for the accounts' staff role, or null for any. */
private fun AdminUserQuery.roleFilter(): String? =
    when (role) {
        AdminUserRole.Any -> null
        AdminUserRole.Admins -> "is_admin"
        AdminUserRole.Moderators -> "is_moderator"
    }

/** This answer, page [number], as a page of accounts; there is a next one while the total goes past it. */
private fun PleromaAdminUserPageEntity.toPage(
    number: Int,
    localHost: String,
): Page<AdminUser> =
    Page(
        items = users.map { it.toAdminUser(localHost) },
        next = Cursor(value = "$PAGE_PARAMETER=${number + 1}").takeIf { number.toLong() * PAGE_SIZE < count },
        previous = null,
    )
