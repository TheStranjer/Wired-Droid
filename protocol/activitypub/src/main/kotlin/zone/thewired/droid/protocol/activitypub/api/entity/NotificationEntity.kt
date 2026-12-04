package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A notification as the Mastodon API describes it. */
@Serializable
internal data class NotificationEntity(
    /** The server's identifier for the notification. */
    val id: String,
    /** What happened, such as `mention`, `reblog`, `favourite`, `follow` or `pleroma:emoji_reaction`. */
    val type: String,
    /** When it happened (ISO 8601). */
    @SerialName("created_at") val createdAt: String,
    /** The account that caused the notification. */
    val account: AccountEntity,
    /** The status involved, or null for types such as `follow`. */
    val status: StatusEntity? = null,
    /** The reaction emoji of a `pleroma:emoji_reaction` notification, if any. */
    val emoji: String? = null,
    /** The image URL of a custom reaction emoji, if any. */
    @SerialName("emoji_url") val emojiUrl: String? = null,
    /** The Pleroma-dialect additions, or null on other servers. */
    val pleroma: NotificationPleromaEntity? = null,
)
