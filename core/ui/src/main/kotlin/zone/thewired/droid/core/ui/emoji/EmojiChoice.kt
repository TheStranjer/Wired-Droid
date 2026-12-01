package zone.thewired.droid.core.ui.emoji

/** One emoji picked: a Unicode emoji, or a custom emoji's shortcode (without colons) and its image. */
public data class EmojiChoice(
    /** The Unicode emoji, or the custom emoji's shortcode. */
    val emoji: String,
    /** The custom emoji's image, or null for a Unicode emoji. */
    val url: String?,
)
