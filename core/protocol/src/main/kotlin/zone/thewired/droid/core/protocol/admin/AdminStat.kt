package zone.thewired.droid.core.protocol.admin

/** One number about the server. */
public data class AdminStat(
    /** What it counts. */
    val kind: AdminStatKind,
    /** The count. */
    val value: Long,
)
