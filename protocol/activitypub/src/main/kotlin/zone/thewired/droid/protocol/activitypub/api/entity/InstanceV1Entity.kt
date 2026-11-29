package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The parts of a server's `/api/v1/instance` document that hold its limits. */
@Serializable
internal data class InstanceV1Entity(
    /** The most characters a post may hold, as older servers and Pleroma publish it. */
    @SerialName("max_toot_chars") val maxTootChars: Int? = null,
    /** The limits object newer servers also publish in the v1 document. */
    val configuration: InstanceV2ConfigurationEntity? = null,
    /** The poll limits in Pleroma's v1 shape. */
    @SerialName("poll_limits") val pollLimits: PollLimitsV1Entity? = null,
)
