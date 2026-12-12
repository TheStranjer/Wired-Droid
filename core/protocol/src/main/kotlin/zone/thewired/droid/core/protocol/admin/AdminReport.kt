package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.model.Post
import kotlin.time.Instant

/** A report filed against an account. */
public data class AdminReport(
    /** The server's id for the report. */
    val id: String,
    /** Where the report stands. */
    val state: AdminReportState,
    /** The reported account. */
    val target: AdminUser,
    /** The account that filed the report. */
    val reporter: AdminUser,
    /** What the reporter wrote; may be empty. */
    val comment: String,
    /** When the report was filed. */
    val createdAt: Instant,
    /** The reported posts. */
    val posts: List<Post>,
    /** The moderators' notes on the report. */
    val notes: List<AdminReportNote>,
    /** The moderator handling it, or null. */
    val assignee: AdminUser?,
    /** Whether this server assigns reports to moderators. */
    val isAssignable: Boolean,
    /** Whether this server keeps notes on reports. */
    val hasNoteSupport: Boolean,
)
