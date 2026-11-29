package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The limits an instance document puts on post text. */
@Serializable
internal data class StatusesConfigEntity(
    /** The most characters a post may hold. */
    @SerialName("max_characters") val maxCharacters: Int? = null,
)
