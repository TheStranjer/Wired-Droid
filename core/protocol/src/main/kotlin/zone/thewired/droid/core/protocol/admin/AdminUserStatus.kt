package zone.thewired.droid.core.protocol.admin

/** Which accounts to list by their state. */
public enum class AdminUserStatus {
    /** Accounts in any state. */
    Any,

    /** Active accounts. */
    Active,

    /** Sign-ups waiting for approval. */
    Pending,

    /** Deactivated or suspended accounts. */
    Deactivated,
}
