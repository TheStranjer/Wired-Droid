package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * One message in a one-to-one chat.
 */
public data class ChatMessage(
    /** The server's id for the message. */
    val id: String,
    /** The id of the chat the message belongs to. */
    val chatId: String,
    /** The id of the account that sent the message. */
    val authorId: String,
    /** The message text, as HTML exactly as the server sent it; it is hostile. */
    val content: String,
    /** When the message was sent. */
    val createdAt: Instant,
    /** The file attached to the message, or null when there is none. */
    val attachment: MediaAttachment?,
    /** The custom emoji used in [content]. */
    val emojis: List<CustomEmoji>,
    /** Whether the user has not read the message yet. */
    val isUnread: Boolean,
)
