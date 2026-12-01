package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The plain-text source of the signed-in account's profile, as `verify_credentials` sends it. */
@Serializable
internal data class AccountSourceEntity(
    /** The biography as the user typed it, in plain text. */
    val note: String = "",
    /** The profile fields as the user typed them; their values are plain text. */
    val fields: List<FieldEntity> = emptyList(),
)
