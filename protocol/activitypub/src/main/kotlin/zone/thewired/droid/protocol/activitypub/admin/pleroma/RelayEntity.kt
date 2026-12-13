package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A relay as the admin API answers it. */
@Serializable
internal data class RelayEntity(
    /** Its actor address. */
    val actor: String,
    /** Whether it accepted. */
    @SerialName("followed_back") val isFollowedBack: Boolean = false,
)
