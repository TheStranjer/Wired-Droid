package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Pleroma's poll limits in the v1 instance document. */
@Serializable
internal data class PollLimitsV1Entity(
    /** The most choices a poll may offer. */
    @SerialName("max_options") val maxOptions: Int? = null,
    /** The most characters one choice may hold. */
    @SerialName("max_option_chars") val maxOptionChars: Int? = null,
    /** The shortest poll duration, in seconds. */
    @SerialName("min_expiration") val minExpiration: Int? = null,
    /** The longest poll duration, in seconds. */
    @SerialName("max_expiration") val maxExpiration: Int? = null,
)
