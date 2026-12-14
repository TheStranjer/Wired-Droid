package zone.thewired.droid.core.database

import androidx.room.Entity

/** One Connected post a reader has had on screen; kept on the phone only. */
@Entity(tableName = "seen_posts", primaryKeys = ["account", "postId"])
public data class SeenPostEntity(
    /** The `storageKey` of the account that saw the post. */
    val account: String,
    /** The post's id. */
    val postId: String,
    /** When the post was first recorded as seen, in milliseconds since the epoch. */
    val firstSeenAtMillis: Long,
    /** How long the post has been in view altogether, in milliseconds. */
    val dwellMillis: Long,
)
