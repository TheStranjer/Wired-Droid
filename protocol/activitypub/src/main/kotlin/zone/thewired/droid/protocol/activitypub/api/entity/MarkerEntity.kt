package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The read marker of one timeline. */
@Serializable
internal data class MarkerEntity(
    /** The newest item the account has read, if any. */
    @SerialName("last_read_id") val lastReadId: String? = null,
    /** How many times the marker has changed, as the server counts. */
    val version: Long = 0,
    /** The Pleroma-dialect additions, or null on other servers. */
    val pleroma: MarkerPleromaEntity? = null,
)
