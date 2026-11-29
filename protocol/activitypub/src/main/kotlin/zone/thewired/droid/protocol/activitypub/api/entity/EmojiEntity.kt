package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A custom emoji that content or a display name may reference as `:shortcode:`. */
@Serializable
internal data class EmojiEntity(
    /** The name between the colons. */
    val shortcode: String,
    /** The animated image's URL. */
    val url: String,
    /** The still image's URL; empty when the server leaves it out. */
    @SerialName("static_url") val staticUrl: String = "",
)
