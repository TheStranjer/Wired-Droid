package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.DirectMessageApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.Response
import zone.thewired.droid.protocol.activitypub.api.entity.ChatEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ChatMessageEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ConversationEntity
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toChat
import zone.thewired.droid.protocol.activitypub.mapping.toChatMessage
import zone.thewired.droid.protocol.activitypub.mapping.toConversation
import java.util.UUID

/** How many conversations or chat messages a page asks for. */
private const val PAGE_SIZE = "20"

/** The path of the conversation list. */
private const val CONVERSATIONS_PATH = "/api/v1/conversations"

/** The path of the paged chat list. */
private const val CHATS_PATH = "/api/v2/pleroma/chats"

/** The path of the chat list of servers that do not page it. */
private const val LEGACY_CHATS_PATH = "/api/v1/pleroma/chats"

/** The header that makes a repeated send request create the message only once. */
private const val IDEMPOTENCY_HEADER = "Idempotency-Key"

/** Conversations and chats through the Mastodon client API and its chat extension. */
internal class ActivityPubDirectMessages(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** The account the calls are made for. */
    account: AccountKey,
    /** What the account's server can do; chats are refused without [Capability.ChatMessages]. */
    private val capabilities: Capabilities,
) : DirectMessageApi {
    /** The host of the account's own server, which decides how handles are written. */
    private val localHost: String = account.server.host

    override suspend fun conversations(cursor: Cursor?): Outcome<Page<ConversationSummary>> {
        val query = mapOf("limit" to PAGE_SIZE).withCursor(cursor)
        val answer = api.get<List<ConversationEntity>>(path = CONVERSATIONS_PATH, query = query)
        return answer.map { response -> response.toPage { it.toConversation(localHost) } }
    }

    override suspend fun chats(cursor: Cursor?): Outcome<Page<Chat>> =
        withChats {
            val query = emptyMap<String, String>().withCursor(cursor)
            val current = api.get<List<ChatEntity>>(path = CHATS_PATH, query = query)
            val isMissing = current is Outcome.Failure && current.error == SessionError.NotFound
            val answer = if (isMissing) api.get<List<ChatEntity>>(path = LEGACY_CHATS_PATH) else current
            answer.map { response -> response.toPage { it.toChat(localHost) } }
        }

    override suspend fun chatMessages(
        chatId: String,
        cursor: Cursor?,
    ): Outcome<Page<ChatMessage>> =
        withChats {
            val query = mapOf("limit" to PAGE_SIZE).withCursor(cursor)
            val answer = api.get<List<ChatMessageEntity>>(path = messagesPath(chatId), query = query)
            answer.map { response -> response.toPage { it.toChatMessage() } }
        }

    override suspend fun sendChatMessage(
        chatId: String,
        text: String,
    ): Outcome<ChatMessage> =
        withChats {
            val headers = mapOf(IDEMPOTENCY_HEADER to UUID.randomUUID().toString())
            api
                .postJson<ChatMessageEntity>(path = messagesPath(chatId), body = text.toBody(), headers = headers)
                .map { it.body.toChatMessage() }
        }

    override suspend fun openChat(accountId: String): Outcome<Chat> =
        withChats {
            api
                .post<ChatEntity>(path = "/api/v1/pleroma/chats/by-account-id/${accountId.encodeURLPathPart()}")
                .map { it.body.toChat(localHost) }
        }

    /** Runs [block] when the server has chats; otherwise refuses without making a request. */
    private suspend fun <T> withChats(block: suspend () -> Outcome<T>): Outcome<T> =
        if (capabilities.has(Capability.ChatMessages)) {
            block()
        } else {
            Outcome.Failure(SessionError.Unsupported(capability = Capability.ChatMessages))
        }
}

/** The path of the messages of the chat [chatId]. */
private fun messagesPath(chatId: String): String = "/api/v1/pleroma/chats/${chatId.encodeURLPathPart()}/messages"

/** The JSON body that sends this text as a chat message. */
private fun String.toBody(): JsonObject = buildJsonObject { put(key = "content", value = this@toBody) }

/** This answer as a page whose items are the entities mapped with [transform], with the cursors the server sent. */
private fun <E, M> Response<List<E>>.toPage(transform: (E) -> M): Page<M> =
    Page(items = body.map(transform), next = next, previous = previous)
