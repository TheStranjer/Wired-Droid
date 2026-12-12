package zone.thewired.droid.core.protocol.admin

import kotlin.time.Instant

/** A moderator's note on a report. */
public data class AdminReportNote(
    /** The server's id for the note. */
    val id: String,
    /** What the note says. */
    val content: String,
    /** When the note was written. */
    val createdAt: Instant,
    /** Who wrote it, when the server says. */
    val authorNickname: String?,
)
