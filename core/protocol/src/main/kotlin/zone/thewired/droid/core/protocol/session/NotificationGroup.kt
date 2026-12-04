package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import kotlin.time.Instant

/** Notifications of one kind about one thing, shown as one row: "alice and 2 others followed you". */
public data class NotificationGroup(
    /** The server's key for the group; stable while the group grows. */
    val key: String,
    /** What caused the notifications. */
    val type: NotificationType,
    /** How many notifications the group holds, at least one. */
    val count: Int,
    /** The id of the newest notification in the group. */
    val newestId: String,
    /** When the newest notification in the group happened. */
    val latestAt: Instant,
    /** Some of the accounts that caused them, newest first; at most a few, even when [count] is larger. */
    val accounts: List<Author>,
    /** The post they are about, or null for kinds such as follows. */
    val post: Post?,
    /** The reaction, for a [NotificationType.Reaction] group; null otherwise. */
    val reaction: Reaction?,
)
