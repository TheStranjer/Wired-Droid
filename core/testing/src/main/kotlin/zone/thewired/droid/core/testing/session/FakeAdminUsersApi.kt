package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED
import zone.thewired.droid.core.testing.session.FakeDefaults.label

/** An [AdminUsersApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminUsersApi : AdminUsersApi {
    /** Every call so far, e.g. `user 2`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [users]. */
    public var users: suspend (AdminUserQuery, Cursor?) -> Outcome<Page<AdminUser>> = { _, _ -> UNSUPPORTED }

    /** The answer to [user]. */
    public var user: suspend (String) -> Outcome<AdminUserDetail> = { UNSUPPORTED }

    /** The answer to [perform]. */
    public var perform: suspend (AdminUser, AdminUserAction) -> Outcome<AdminUserDetail?> = { _, _ -> UNSUPPORTED }

    /** The answer to [setPolicy]. */
    public var setPolicy: suspend (AdminUser, AdminPolicy, Boolean) -> Outcome<AdminUserDetail> =
        { _, _, _ -> UNSUPPORTED }

    override suspend fun users(
        query: AdminUserQuery,
        cursor: Cursor?,
    ): Outcome<Page<AdminUser>> {
        calls += "users ${query.text}|${query.origin}|${query.status}|${query.role} ${label(cursor)}"
        return users.invoke(query, cursor)
    }

    override suspend fun user(id: String): Outcome<AdminUserDetail> {
        calls += "user $id"
        return user.invoke(id)
    }

    override suspend fun perform(
        user: AdminUser,
        action: AdminUserAction,
    ): Outcome<AdminUserDetail?> {
        calls += "perform ${user.id} ${action.name}"
        return perform.invoke(user, action)
    }

    override suspend fun setPolicy(
        user: AdminUser,
        policy: AdminPolicy,
        isOn: Boolean,
    ): Outcome<AdminUserDetail> {
        calls += "setPolicy ${user.id} ${policy.name} $isOn"
        return setPolicy.invoke(user, policy, isOn)
    }
}
