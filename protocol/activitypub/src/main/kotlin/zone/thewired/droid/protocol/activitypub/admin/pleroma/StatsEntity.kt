package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The stats as the Pleroma admin API answers them. */
@Serializable
internal data class StatsEntity(
    /** Post counts by visibility name. */
    @SerialName("status_visibility") val visibility: Map<String, Long> = emptyMap(),
)
