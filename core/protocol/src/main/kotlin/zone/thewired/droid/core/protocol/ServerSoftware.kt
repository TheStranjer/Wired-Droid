package zone.thewired.droid.core.protocol

/** The software a server reports running, as data for display and diagnostics only. */
public data class ServerSoftware(
    /** The software's name as the server reports it, lowercase. */
    val name: String,
    /** The version string as the server reports it. */
    val version: String,
)
