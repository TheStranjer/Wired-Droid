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
    /** The group the server files it under; absent when it has none. */
    val category: String? = null,
    /** Whether the server wants it offered in pickers; true when the server leaves it out. */
    @SerialName("visible_in_picker") val isVisibleInPicker: Boolean = true,
    /** The instance a remote emoji comes from; absent for local ones. */
    val domain: String? = null,
)
