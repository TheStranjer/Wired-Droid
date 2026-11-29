package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * A one-to-one chat with another account, kept outside the post timeline.
 */
public data class Chat(
    /** The server's id for the chat. */
    val id: String,
    /** The other account in the chat. */
    val participant: Author,
    /** The newest message, or null when the chat has none. */
    val lastMessage: ChatMessage?,
    /** How many messages the user has not read. */
    val unreadCount: Int,
    /** When the chat last changed. */
    val updatedAt: Instant,
)
