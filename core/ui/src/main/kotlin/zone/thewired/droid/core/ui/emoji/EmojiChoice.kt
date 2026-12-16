package zone.thewired.droid.core.ui.emoji

/** One emoji picked: a Unicode emoji, or a custom emoji's shortcode (without colons) and its image. */
public data class EmojiChoice(
    /** The Unicode emoji, or the custom emoji's shortcode. */
    val emoji: String,
    /** The custom emoji's image, or null for a Unicode emoji. */
    val url: String?,
    /** What a screen reader calls it: a Unicode emoji's name; null to read the emoji or shortcode itself. */
    val name: String? = null,
    /** The Unicode emoji in the five skin tones, lightest first; empty when it has none or is custom. */
    val skinTones: List<String> = emptyList(),
)
