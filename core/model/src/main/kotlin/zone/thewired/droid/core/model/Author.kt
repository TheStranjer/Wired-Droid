package zone.thewired.droid.core.model

/**
 * The account that wrote a post or boosted one.
 */
public data class Author(
    /** The server's id for the account. */
    val id: String,
    /** The account's handle. */
    val handle: Handle,
    /** The name to show; may be empty (show the handle then) and may contain `:shortcode:` emoji. */
    val displayName: String,
    /** The URL of the avatar image, or null when there is none. */
    val avatarUrl: String?,
    /** The custom emoji used in [displayName]. */
    val emojis: List<CustomEmoji>,
    /** Whether the account is an automated one. */
    val isBot: Boolean,
    /** Whether the account approves its followers by hand. */
    val isLocked: Boolean,
)
