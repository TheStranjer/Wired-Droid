package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One emoji reaction on a status, with how many accounts used it. */
@Serializable
internal data class EmojiReactionEntity(
    /** The emoji itself, or the shortcode (without colons) for a custom emoji. */
    val name: String,
    /** How many accounts reacted with it. */
    val count: Int = 0,
    /** Whether the signed-in account reacted with it. */
    @SerialName("me") val isMine: Boolean = false,
    /** The image URL of a custom emoji, or null for a Unicode emoji. */
    val url: String? = null,
    /** The accounts that reacted, when the server lists them. */
    val accounts: List<AccountEntity> = emptyList(),
)
