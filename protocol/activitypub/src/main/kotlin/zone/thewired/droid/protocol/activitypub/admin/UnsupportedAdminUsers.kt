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
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The admin users of a family whose accounts are not built yet: every call is unsupported. */
internal object UnsupportedAdminUsers : AdminUsersApi {
    override suspend fun users(
        query: AdminUserQuery,
        cursor: Cursor?,
    ): Outcome<Page<AdminUser>> = UNSUPPORTED

    override suspend fun user(id: String): Outcome<AdminUserDetail> = UNSUPPORTED

    override suspend fun perform(
        user: AdminUser,
        action: AdminUserAction,
    ): Outcome<AdminUserDetail?> = UNSUPPORTED

    override suspend fun setPolicy(
        user: AdminUser,
        policy: AdminPolicy,
        isOn: Boolean,
    ): Outcome<AdminUserDetail> = UNSUPPORTED
}
