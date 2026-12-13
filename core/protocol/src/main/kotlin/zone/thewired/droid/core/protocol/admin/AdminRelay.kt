package zone.thewired.droid.core.protocol.admin

/** A relay the server follows. */
public data class AdminRelay(
    /** The relay's actor address. */
    val actor: String,
    /** Whether the relay accepted the follow; false while it is pending. */
    val isFollowedBack: Boolean,
)
