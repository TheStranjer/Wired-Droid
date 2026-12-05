package zone.thewired.droid.core.protocol.session

/** How far the account has read a timeline, as the server keeps it. */
public data class Marker(
    /** The id of the newest timeline entry the account has seen: a boost's own id for a boost. */
    val lastReadId: String,
    /** The server's count of the changes to this marker. */
    val version: Long,
)
