package zone.thewired.droid.core.protocol.admin

/** Where the accounts to list are. */
public enum class AdminUserOrigin {
    /** Accounts from anywhere. */
    Any,

    /** Accounts of this server. */
    Local,

    /** Accounts of other servers. */
    Remote,
}
