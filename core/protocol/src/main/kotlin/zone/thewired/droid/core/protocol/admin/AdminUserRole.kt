package zone.thewired.droid.core.protocol.admin

/** Which accounts to list by their staff role. */
public enum class AdminUserRole {
    /** Accounts with or without a role. */
    Any,

    /** Administrators only. */
    Admins,

    /** Moderators only. */
    Moderators,
}
