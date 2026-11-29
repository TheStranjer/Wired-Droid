package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.DirectMessageApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [DirectMessageApi] whose answers a test sets and whose calls it can read back. */
public class FakeDirectMessageApi : DirectMessageApi {
    /** Every call so far, e.g. `chats null`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [conversations]. */
    public var conversations: suspend (Cursor?) -> Outcome<Page<ConversationSummary>> = { UNSUPPORTED }

    /** The answer to [chats]. */
    public var chats: suspend (Cursor?) -> Outcome<Page<Chat>> = { UNSUPPORTED }

    /** The answer to [chatMessages]. */
    public var chatMessages: suspend (String, Cursor?) -> Outcome<Page<ChatMessage>> = { _, _ -> UNSUPPORTED }

    /** The answer to [sendChatMessage]. */
    public var sendChatMessage: suspend (String, String) -> Outcome<ChatMessage> = { _, _ -> UNSUPPORTED }

    /** The answer to [openChat]. */
    public var openChat: suspend (String) -> Outcome<Chat> = { UNSUPPORTED }

    override suspend fun conversations(cursor: Cursor?): Outcome<Page<ConversationSummary>> {
        calls += "conversations ${FakeDefaults.label(cursor)}"
        return conversations.invoke(cursor)
    }

    override suspend fun chats(cursor: Cursor?): Outcome<Page<Chat>> {
        calls += "chats ${FakeDefaults.label(cursor)}"
        return chats.invoke(cursor)
    }

    override suspend fun chatMessages(
        chatId: String,
        cursor: Cursor?,
    ): Outcome<Page<ChatMessage>> {
        calls += "chatMessages $chatId ${FakeDefaults.label(cursor)}"
        return chatMessages.invoke(chatId, cursor)
    }

    override suspend fun sendChatMessage(
        chatId: String,
        text: String,
    ): Outcome<ChatMessage> {
        calls += "sendChatMessage $chatId $text"
        return sendChatMessage.invoke(chatId, text)
    }

    override suspend fun openChat(accountId: String): Outcome<Chat> {
        calls += "openChat $accountId"
        return openChat.invoke(accountId)
    }
}
