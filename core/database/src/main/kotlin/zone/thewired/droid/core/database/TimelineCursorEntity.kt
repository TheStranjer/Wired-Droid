package zone.thewired.droid.core.database

import androidx.room.Entity

/** Where the cached part of a timeline ends, and when it was last loaded from the top. */
@Entity(tableName = "timeline_cursors", primaryKeys = ["account", "timeline"])
public data class TimelineCursorEntity(
    /** The `storageKey` of the account that read the timeline. */
    val account: String,
    /** Which timeline, as in [TimelinePostEntity.timeline]. */
    val timeline: String,
    /** The server's cursor of the next older page, or null when the timeline's end was reached. */
    val next: String?,
    /** The position the next older post gets. */
    val nextPosition: Long,
    /** When the timeline was last loaded from the top, in milliseconds since the epoch. */
    val refreshedAtMillis: Long,
    /** The key of the post at the top of the screen when the reader last left the timeline, or null for its top. */
    val anchorKey: String? = null,
)
