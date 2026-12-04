package zone.thewired.droid.core.database

import androidx.room.Entity
import androidx.room.Index

/** One post of a cached timeline. */
@Entity(
    tableName = "timeline_posts",
    primaryKeys = ["account", "timeline", "postId"],
    indices = [Index(value = ["account", "timeline", "position"]), Index(value = ["account", "postId"])],
)
public data class TimelinePostEntity(
    /** The `storageKey` of the account that read the timeline. */
    val account: String,
    /** Which timeline: `home`, `local`, `federated`, `list:<id>` or `tag:<name>`. */
    val timeline: String,
    /** The post's key in the timeline: its id, or the boost's id when it was boosted into it. */
    val postId: String,
    /** Where the post stands in the timeline: 0 is the newest, larger is older. */
    val position: Long,
    /** The post, encoded by the caller. */
    val payload: String,
)
