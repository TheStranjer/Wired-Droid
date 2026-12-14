package zone.thewired.droid.protocol.activitypub.admin.wired

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What Connected led to, in the Connected report. */
@Serializable
internal data class DiscoveryStatusEntity(
    /** Follows made from the Connected timeline in the last 30 days. */
    @SerialName("follows_from_connected_30d") val followsFromConnected30d: Long = 0,
)
