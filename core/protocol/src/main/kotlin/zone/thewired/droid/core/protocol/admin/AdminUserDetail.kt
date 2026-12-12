package zone.thewired.droid.core.protocol.admin

/** An account with what staff can do to it on this server. */
public data class AdminUserDetail(
    /** The account. */
    val user: AdminUser,
    /** The actions that apply, in the order to offer them. */
    val actions: List<AdminUserAction>,
    /** The policies this server can turn on or off for the account; whether each is on is in [AdminUser.policies]. */
    val policies: List<AdminPolicy>,
)
