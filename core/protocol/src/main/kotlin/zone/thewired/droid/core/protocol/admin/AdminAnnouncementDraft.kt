package zone.thewired.droid.core.protocol.admin

import kotlin.time.Instant

/** What an admin writes to post or change an announcement. */
public data class AdminAnnouncementDraft(
    /** The text; plain text. */
    val text: String,
    /** When it starts showing; null for now. */
    val startsAt: Instant? = null,
    /** When it stops showing; null for never. */
    val endsAt: Instant? = null,
    /** Whether only the dates count. */
    val isAllDay: Boolean = false,
)
