package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The session's admin users: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminUsers(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminUsersApi {
    override suspend fun users(
        query: AdminUserQuery,
        cursor: Cursor?,
    ): Outcome<Page<AdminUser>> = families.call { it.users.users(query = query, cursor = cursor) }

    override suspend fun user(id: String): Outcome<AdminUserDetail> = families.call { it.users.user(id) }

    override suspend fun perform(
        user: AdminUser,
        action: AdminUserAction,
    ): Outcome<AdminUserDetail?> = families.call { it.users.perform(user = user, action = action) }

    override suspend fun setPolicy(
        user: AdminUser,
        policy: AdminPolicy,
        isOn: Boolean,
    ): Outcome<AdminUserDetail> = families.call { it.users.setPolicy(user = user, policy = policy, isOn = isOn) }
}
