package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The limits an instance document puts on polls. */
@Serializable
internal data class PollsConfigEntity(
    /** The most choices a poll may offer. */
    @SerialName("max_options") val maxOptions: Int? = null,
    /** The most characters one choice may hold. */
    @SerialName("max_characters_per_option") val maxCharactersPerOption: Int? = null,
    /** The shortest poll duration, in seconds. */
    @SerialName("min_expiration") val minExpiration: Int? = null,
    /** The longest poll duration, in seconds. */
    @SerialName("max_expiration") val maxExpiration: Int? = null,
)
