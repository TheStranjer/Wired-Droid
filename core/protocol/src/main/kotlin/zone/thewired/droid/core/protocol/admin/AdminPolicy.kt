package zone.thewired.droid.core.protocol.admin

/** A moderation policy a server can put on an account. */
public enum class AdminPolicy {
    /** Every attachment the account posts is marked sensitive. */
    ForceSensitiveMedia,

    /** Attachments are removed from the account's posts. */
    StripMedia,

    /** The account's public posts are made unlisted. */
    ForceUnlisted,

    /** The account's posts reach only its followers. */
    Sandbox,

    /** Remote accounts cannot follow the account. */
    DisableRemoteSubscription,

    /** Nobody new can follow the account. */
    DisableAnySubscription,

    /** The account's posts are not delivered to other servers. */
    Quarantine,
}
