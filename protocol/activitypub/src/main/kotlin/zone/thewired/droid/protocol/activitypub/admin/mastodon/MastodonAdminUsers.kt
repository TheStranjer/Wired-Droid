package zone.thewired.droid.protocol.activitypub.admin.mastodon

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
import zone.thewired.droid.protocol.activitypub.admin.MASTODON_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.admin.andThen
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.pageQuery
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** Where Mastodon's admin accounts are, version 1. */
private const val ACCOUNTS_PATH = "$MASTODON_ADMIN_ROOT/accounts"

/** Where Mastodon lists admin accounts with its newer filters. */
private const val ACCOUNTS_V2_PATH = "/api/v2/admin/accounts"

/** The query parameter that filters by the accounts' state. */
private const val STATUS_PARAMETER = "status"

/** Mastodon's accounts admin, through [api]; [localHost] completes local handles. */
internal class MastodonAdminUsers(
    /** Calls the server. */
    private val api: ApiClient,
    /** The host of the server's own accounts, for handles. */
    private val localHost: String,
) : AdminUsersApi {
    override suspend fun users(
        query: AdminUserQuery,
        cursor: Cursor?,
    ): Outcome<Page<AdminUser>> {
        val parameters = query.mastodonFilters() + pageQuery(cursor)
        return api
            .get<List<MastodonAdminAccountEntity>>(path = ACCOUNTS_V2_PATH, query = parameters)
            .map { response ->
                Page(
                    items = response.body.map { it.toAdminUser(localHost) },
                    next = response.next,
                    previous = response.previous,
                )
            }
    }

    override suspend fun user(id: String): Outcome<AdminUserDetail> =
        api
            .get<MastodonAdminAccountEntity>(path = "$ACCOUNTS_PATH/$id")
            .map { mastodonDetail(it.body.toAdminUser(localHost)) }

    override suspend fun perform(
        user: AdminUser,
        action: AdminUserAction,
    ): Outcome<AdminUserDetail?> {
        val call = MASTODON_USER_CALLS[action] ?: return UNSUPPORTED
        val sent = send(id = user.id, call = call)
        return if (action in MASTODON_REMOVING) sent.map { null } else sent.andThen { user(user.id) }
    }

    override suspend fun setPolicy(
        user: AdminUser,
        policy: AdminPolicy,
        isOn: Boolean,
    ): Outcome<AdminUserDetail> = UNSUPPORTED

    /** Sends [call] for the account [id], ignoring the answer's body. */
    private suspend fun send(
        id: String,
        call: MastodonUserCall,
    ): Outcome<Response<Unit>> =
        when (call) {
            is MastodonUserCall.Post -> {
                api.post<Unit>(path = "$ACCOUNTS_PATH/$id/${call.path}")
            }

            is MastodonUserCall.Action -> {
                api.post<Unit>(path = "$ACCOUNTS_PATH/$id/action", form = mapOf("type" to listOf(call.type)))
            }

            MastodonUserCall.Remove -> {
                api.delete<Unit>(path = "$ACCOUNTS_PATH/$id")
            }
        }
}

/** Mastodon's query parameters for what this query lists. */
internal fun AdminUserQuery.mastodonFilters(): Map<String, String> =
    listOfNotNull(originFilter(), statusFilter(), roleFilter(), usernameFilter()).toMap()

/** The filter for where the accounts are, or null for anywhere. */
private fun AdminUserQuery.originFilter(): Pair<String, String>? =
    when (origin) {
        AdminUserOrigin.Any -> null
        AdminUserOrigin.Local -> "origin" to "local"
        AdminUserOrigin.Remote -> "origin" to "remote"
    }

/** The filter for the accounts' state, or null for any. */
private fun AdminUserQuery.statusFilter(): Pair<String, String>? =
    when (status) {
        AdminUserStatus.Any -> null
        AdminUserStatus.Active -> STATUS_PARAMETER to "active"
        AdminUserStatus.Pending -> STATUS_PARAMETER to "pending"
        AdminUserStatus.Deactivated -> STATUS_PARAMETER to "suspended"
    }

/** The filter for staff, or null for any role; Mastodon cannot tell admins from moderators here. */
private fun AdminUserQuery.roleFilter(): Pair<String, String>? =
    when (role) {
        AdminUserRole.Any -> null
        AdminUserRole.Admins, AdminUserRole.Moderators -> "permissions" to "staff"
    }

/** The filter for the start of the username, or null when the text is blank. */
private fun AdminUserQuery.usernameFilter(): Pair<String, String>? =
    text
        .trim()
        .takeIf { it.isNotEmpty() }
        ?.let { "username" to it }
