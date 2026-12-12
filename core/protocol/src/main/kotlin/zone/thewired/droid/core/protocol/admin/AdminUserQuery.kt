package zone.thewired.droid.core.protocol.admin

/** What to list: accounts matching [text] (name, handle or email), from [origin], in [status], with [role]. */
public data class AdminUserQuery(
    /** What the name, handle or email has to match; empty for every account. */
    val text: String = "",
    /** Where the accounts are. */
    val origin: AdminUserOrigin = AdminUserOrigin.Any,
    /** The state the accounts are in. */
    val status: AdminUserStatus = AdminUserStatus.Any,
    /** The staff role the accounts have. */
    val role: AdminUserRole = AdminUserRole.Any,
)
