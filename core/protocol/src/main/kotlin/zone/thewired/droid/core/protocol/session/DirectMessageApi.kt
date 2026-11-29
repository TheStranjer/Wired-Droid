package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.ConversationSummary

/**
 * Private messages: direct-visibility conversations and one-to-one chats.
 */
public interface DirectMessageApi {
    /** One page of direct-visibility conversations, starting at [cursor] or at the newest when null. */
    public suspend fun conversations(cursor: Cursor?): Outcome<Page<ConversationSummary>>

    /** One page of chats, starting at [cursor] or at the newest when null. */
    public suspend fun chats(cursor: Cursor?): Outcome<Page<Chat>>

    /** One page of the messages in the chat [chatId], starting at [cursor] or at the newest when null. */
    public suspend fun chatMessages(
        chatId: String,
        cursor: Cursor?,
    ): Outcome<Page<ChatMessage>>

    /** Sends [text] to the chat [chatId]. */
    public suspend fun sendChatMessage(
        chatId: String,
        text: String,
    ): Outcome<ChatMessage>

    /** The chat with the account [accountId], created when it does not exist yet. */
    public suspend fun openChat(accountId: String): Outcome<Chat>
}
