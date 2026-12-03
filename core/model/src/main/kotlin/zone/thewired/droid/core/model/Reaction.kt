package zone.thewired.droid.core.model

/**
 * An emoji reaction on a post, with how many people used it.
 */
public data class Reaction(
    /** The emoji: a Unicode emoji, or a custom emoji's shortcode. */
    val emoji: String,
    /** The URL of the emoji's image; set for a custom emoji reaction, null otherwise. */
    val url: String?,
    /** The number of people who reacted with it. */
    val count: Int,
    /** Whether the signed-in account reacted with it. */
    val isMine: Boolean,
)

/** What to call this reaction's emoji aloud: the emoji, or a remote custom emoji's shortcode without its `@host`. */
public val Reaction.spokenName: String
    get() = emoji.substringBefore('@')
