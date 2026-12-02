package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What Pleroma-dialect servers add to a read marker. */
@Serializable
internal data class MarkerPleromaEntity(
    /** How many items the account has not read, as the server counts them. */
    @SerialName("unread_count") val unreadCount: Int? = null,
)
