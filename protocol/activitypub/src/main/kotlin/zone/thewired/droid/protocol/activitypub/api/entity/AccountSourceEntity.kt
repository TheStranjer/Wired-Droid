package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The plain-text source of the signed-in account's profile, as `verify_credentials` sends it. */
@Serializable
internal data class AccountSourceEntity(
    /** The biography as the user typed it, in plain text. */
    val note: String = "",
    /** The profile fields as the user typed them; their values are plain text. */
    val fields: List<FieldEntity> = emptyList(),
    /** The visibility the user's posts default to: public, unlisted, private or direct. */
    val privacy: String? = null,
    /** The user's default post language, an ISO 639 code; may be empty. */
    val language: String? = null,
    /** Whether the user's media is marked sensitive by default. */
    @SerialName("sensitive") val isSensitive: Boolean? = null,
)
