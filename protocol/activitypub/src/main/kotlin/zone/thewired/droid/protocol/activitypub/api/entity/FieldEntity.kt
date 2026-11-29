package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One name and value pair on an account's profile. */
@Serializable
internal data class FieldEntity(
    /** The field's label. */
    val name: String,
    /** The field's value, as HTML. */
    val value: String,
    /** When the linked page proved ownership (ISO 8601), or null when it did not. */
    @SerialName("verified_at") val verifiedAt: String? = null,
)
