package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The accounts on and known to the server, for staff. */
public interface AdminUsersApi {
    /** One page of the accounts matching [query], starting at [cursor]. */
    public suspend fun users(
        query: AdminUserQuery,
        cursor: Cursor?,
    ): Outcome<Page<AdminUser>>

    /** The account [id] with what can be done to it. */
    public suspend fun user(id: String): Outcome<AdminUserDetail>

    /** Does [action] to [user]; answers the account as it now is, or null when it no longer exists. */
    public suspend fun perform(
        user: AdminUser,
        action: AdminUserAction,
    ): Outcome<AdminUserDetail?>

    /** Turns [policy] on ([isOn]) or off for [user]; answers the account as it now is. */
    public suspend fun setPolicy(
        user: AdminUser,
        policy: AdminPolicy,
        isOn: Boolean,
    ): Outcome<AdminUserDetail>
}
