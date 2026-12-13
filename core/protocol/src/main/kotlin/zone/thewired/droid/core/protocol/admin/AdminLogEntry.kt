package zone.thewired.droid.core.protocol.admin

import kotlin.time.Instant

/** One thing a staff member did. */
public data class AdminLogEntry(
    /** The server's id for the entry. */
    val id: String,
    /** The server's sentence about it, plain text. */
    val message: String,
    /** The server's name for the action, such as `deactivate`; empty when it names none. */
    val action: String,
    /** The nickname of the staff member who did it, or null when the entry names none. */
    val actor: String?,
    /** When it happened. */
    val time: Instant,
)
