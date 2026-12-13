package zone.thewired.droid.core.protocol.admin

/** A web frontend the server knows. */
public data class AdminFrontend(
    /** Its name, such as admin-fe. */
    val name: String,
    /** The version it installs by default, or null when the server names none. */
    val ref: String?,
    /** Where its source lives, or null. */
    val repository: String?,
    /** Whether some version of it is installed. */
    val isInstalled: Boolean,
    /** The versions installed. */
    val installedRefs: List<String>,
)
