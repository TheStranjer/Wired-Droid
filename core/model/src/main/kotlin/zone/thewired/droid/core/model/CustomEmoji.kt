package zone.thewired.droid.core.model

/**
 * A custom emoji a server offers, written `:shortcode:` in text.
 */
public data class CustomEmoji(
    /** The name between the colons, without them. */
    val shortcode: String,
    /** The URL of the emoji's image. */
    val url: String,
    /** The group the server files it under, or null when it has none. */
    val category: String? = null,
    /** Whether the server wants it offered in pickers. */
    val isVisibleInPicker: Boolean = true,
)
