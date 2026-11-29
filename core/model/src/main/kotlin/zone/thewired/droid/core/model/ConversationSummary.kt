package zone.thewired.droid.core.model

/**
 * A thread of direct-visibility posts between the signed-in account and others.
 */
public data class ConversationSummary(
    /** The server's id for the conversation. */
    val id: String,
    /** The other accounts in the conversation. */
    val participants: List<Author>,
    /** The newest post in the conversation, or null when it has none. */
    val lastPost: Post?,
    /** Whether the conversation has posts the user has not read. */
    val isUnread: Boolean,
)
