package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.DirectMessageApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Direct conversations and chats through the Mastodon client API; not built yet. */
internal class ActivityPubDirectMessages(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : DirectMessageApi {
    override suspend fun conversations(cursor: Cursor?): Outcome<Page<ConversationSummary>> = UNSUPPORTED

    override suspend fun chats(cursor: Cursor?): Outcome<Page<Chat>> = UNSUPPORTED

    override suspend fun chatMessages(
        chatId: String,
        cursor: Cursor?,
    ): Outcome<Page<ChatMessage>> = UNSUPPORTED

    override suspend fun sendChatMessage(
        chatId: String,
        text: String,
    ): Outcome<ChatMessage> = UNSUPPORTED

    override suspend fun openChat(accountId: String): Outcome<Chat> = UNSUPPORTED
}
