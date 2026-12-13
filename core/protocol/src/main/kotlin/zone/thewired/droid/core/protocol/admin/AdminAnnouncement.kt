package zone.thewired.droid.core.protocol.admin

import kotlin.time.Instant

/** An announcement to every user of the server, as admins see it. */
public data class AdminAnnouncement(
    /** The server's id for it. */
    val id: String,
    /** The text the admin wrote, as plain text. */
    val text: String,
    /** When it starts showing, or null when it shows from the start. */
    val startsAt: Instant?,
    /** When it stops showing, or null when it never stops. */
    val endsAt: Instant?,
    /** Whether only the dates of [startsAt] and [endsAt] count, not their times. */
    val isAllDay: Boolean,
    /** When it was posted. */
    val publishedAt: Instant,
)
