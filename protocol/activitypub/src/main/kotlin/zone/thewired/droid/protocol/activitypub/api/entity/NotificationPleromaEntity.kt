package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The Pleroma-dialect additions to a notification. */
@Serializable
internal data class NotificationPleromaEntity(
    /** Whether the account has seen the notification. */
    @SerialName("is_seen") val isSeen: Boolean? = null,
)
