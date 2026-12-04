package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A group of notifications as the grouped notification list describes it. */
@Serializable
internal data class NotificationGroupEntity(
    /** The server's key for the group. */
    @SerialName("group_key") val groupKey: String,
    /** How many notifications the group holds. */
    @SerialName("notifications_count") val notificationsCount: Int = 1,
    /** What happened, with the same names as a single notification's type. */
    val type: String,
    /** The id of the newest notification; Mastodon sends a number, other servers a string. */
    @SerialName("most_recent_notification_id")
    @Serializable(with = LenientIdSerializer::class)
    val mostRecentNotificationId: String,
    /** When the newest notification on this page happened (ISO 8601). */
    @SerialName("latest_page_notification_at") val latestPageNotificationAt: String? = null,
    /** The ids of some of the accounts that caused the notifications, newest first. */
    @SerialName("sample_account_ids") val sampleAccountIds: List<String> = emptyList(),
    /** The id of the status involved, or null for types such as `follow`. */
    @SerialName("status_id") val statusId: String? = null,
    /** The reaction emoji of a `pleroma:emoji_reaction` group, if any. */
    val emoji: String? = null,
    /** The image URL of a custom reaction emoji, if any. */
    @SerialName("emoji_url") val emojiUrl: String? = null,
)
