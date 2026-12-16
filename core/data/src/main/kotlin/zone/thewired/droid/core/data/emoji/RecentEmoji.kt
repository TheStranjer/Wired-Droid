package zone.thewired.droid.core.data.emoji

import kotlinx.serialization.Serializable

/**
 * One emoji the reader picked: a Unicode emoji, or a custom emoji's shortcode (`blobcat` or `blobcat@host`) with its
 * image.
 */
@Serializable
public data class RecentEmoji(
    /** The Unicode emoji, or the custom emoji's shortcode without colons. */
    val emoji: String,
    /** The custom emoji's image, or null for a Unicode emoji. */
    val url: String? = null,
)
