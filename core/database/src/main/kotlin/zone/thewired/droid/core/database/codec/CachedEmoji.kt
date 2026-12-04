package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a custom emoji. */
@Serializable
internal data class CachedEmoji(
    /** The name between the colons. */
    val shortcode: String,
    /** The URL of the image. */
    val url: String,
    /** The server's group for it, or null. */
    val category: String?,
    /** Whether pickers offer it. */
    val isVisibleInPicker: Boolean,
)
