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
    /**
     * The instance a remote emoji comes from, which a reaction names as `shortcode@domain`; null for the account's
     * own server's.
     */
    val domain: String? = null,
)

/** The name a reaction sends for this emoji: the shortcode, with `@domain` for a remote one. */
public val CustomEmoji.reactionName: String
    get() = domain?.let { "$shortcode@$it" } ?: shortcode
