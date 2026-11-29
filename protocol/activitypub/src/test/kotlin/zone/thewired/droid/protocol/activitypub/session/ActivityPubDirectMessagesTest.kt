package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ChatEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ChatMessageEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ConversationEntity
import zone.thewired.droid.protocol.activitypub.mapping.toChat
import zone.thewired.droid.protocol.activitypub.mapping.toChatMessage
import zone.thewired.droid.protocol.activitypub.mapping.toConversation
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActivityPubDirectMessagesTest {
    private val host = "example.social"
    private val withChats = Capabilities(setOf(Capability.ChatMessages))
    private val refused = Outcome.Failure(SessionError.Unsupported(capability = Capability.ChatMessages))

    private val chatEntities = ApiJson.decodeFromString<List<ChatEntity>>(fixture("chats"))
    private val messageEntities = ApiJson.decodeFromString<List<ChatMessageEntity>>(fixture("chat-messages"))
    private val expectedChats = chatEntities.map { it.toChat(host) }
    private val expectedMessages = messageEntities.map { it.toChatMessage() }

    private fun fixture(name: String): String = Fixtures.read("api/$name.json")

    private fun messages(
        answers: Map<String, MockAnswer>,
        capabilities: Capabilities = withChats,
    ): Pair<MockApi, ActivityPubDirectMessages> {
        val server = MockApi(answers)
        return server to ActivityPubDirectMessages(server.client, server.account, capabilities)
    }

    private fun body(request: HttpRequestData): JsonObject =
        assertIs<JsonObject>(ApiJson.parseToJsonElement(assertIs<TextContent>(request.body).text))

    @Test
    fun `conversations asks for twenty and maps the page`() =
        runTest {
            val link = """<https://example.social/api/v1/conversations?max_id=300>; rel="next""""
            val (server, dm) =
                messages(
                    mapOf("/api/v1/conversations" to MockAnswer(fixture("conversations"), link = link)),
                    Capabilities(emptySet()),
                )
            val expected =
                ApiJson.decodeFromString<List<ConversationEntity>>(fixture("conversations")).map {
                    it.toConversation(host)
                }
            val outcome = dm.conversations(null)
            assertEquals(Outcome.Success(Page(items = expected, next = Cursor("max_id=300"), previous = null)), outcome)
            assertEquals(HttpMethod.Get, server.requests.single().method)
            assertEquals("/api/v1/conversations", server.path())
            assertEquals("20", server.parameters()["limit"])
        }

    @Test
    fun `conversations append the cursor`() =
        runTest {
            val (server, dm) = messages(mapOf("/api/v1/conversations" to MockAnswer("[]")))
            val outcome = dm.conversations(Cursor("max_id=300"))
            assertEquals(Outcome.Success(Page(items = emptyList(), next = null, previous = null)), outcome)
            assertEquals("300", server.parameters()["max_id"])
            assertEquals("20", server.parameters()["limit"])
        }

    @Test
    fun `chats read the paged list with the cursor`() =
        runTest {
            val link =
                """<https://example.social/api/v2/pleroma/chats?max_id=9001>; rel="next", """ +
                    """<https://example.social/api/v2/pleroma/chats?min_id=9005>; rel="prev""""
            val (server, dm) = messages(mapOf("/api/v2/pleroma/chats" to MockAnswer(fixture("chats"), link = link)))
            val outcome = dm.chats(Cursor("max_id=9100"))
            assertEquals(Outcome.Success(Page(expectedChats, Cursor("max_id=9001"), Cursor("min_id=9005"))), outcome)
            assertEquals("/api/v2/pleroma/chats", server.path())
            assertEquals("9100", server.parameters()["max_id"])
        }

    @Test
    fun `chats fall back to the unpaged list when the paged one is missing`() =
        runTest {
            val answers =
                mapOf(
                    "/api/v2/pleroma/chats" to MockAnswer("", status = HttpStatusCode.NotFound),
                    "/api/v1/pleroma/chats" to MockAnswer(fixture("chats")),
                )
            val (server, dm) = messages(answers)
            val outcome = dm.chats(null)
            assertEquals(Outcome.Success(Page(items = expectedChats, next = null, previous = null)), outcome)
            assertEquals(
                listOf("/api/v2/pleroma/chats", "/api/v1/pleroma/chats"),
                server.requests.map { it.url.encodedPath },
            )
            val legacyUrl = server.requests.last().url
            assertTrue(legacyUrl.parameters.isEmpty())
        }

    @Test
    fun `chats fail as not found when neither list exists`() =
        runTest {
            val (_, dm) = messages(emptyMap<String, MockAnswer>().withMissing())
            assertEquals(Outcome.Failure(SessionError.NotFound), dm.chats(null))
        }

    @Test
    fun `chat messages ask for twenty with the cursor and keep the server order`() =
        runTest {
            val (server, dm) =
                messages(
                    mapOf("/api/v1/pleroma/chats/9001/messages" to MockAnswer(fixture("chat-messages"))),
                )
            val outcome = dm.chatMessages("9001", Cursor("max_id=70001"))
            assertEquals(Outcome.Success(Page(items = expectedMessages, next = null, previous = null)), outcome)
            assertEquals(HttpMethod.Get, server.requests.single().method)
            assertEquals("20", server.parameters()["limit"])
            assertEquals("70001", server.parameters()["max_id"])
        }

    @Test
    fun `sending posts the content as json with a fresh idempotency key`() =
        runTest {
            val one = messageEntities.first()
            val json =
                ApiJson
                    .parseToJsonElement(fixture("chat-messages"))
                    .jsonArray
                    .first()
                    .toString()
            val (server, dm) = messages(mapOf("/api/v1/pleroma/chats/9001/messages" to MockAnswer(json)))
            assertEquals(Outcome.Success(one.toChatMessage()), dm.sendChatMessage("9001", "hello"))
            assertIs<Outcome.Success<*>>(dm.sendChatMessage("9001", "again"))
            val (first, second) = server.requests
            assertEquals(HttpMethod.Post, first.method)
            assertEquals(JsonObject(mapOf("content" to JsonPrimitive("hello"))), body(first))
            assertEquals(JsonObject(mapOf("content" to JsonPrimitive("again"))), body(second))
            val key = first.headers["Idempotency-Key"]
            assertTrue(!key.isNullOrBlank())
            assertNotEquals(key, second.headers["Idempotency-Key"])
        }

    @Test
    fun `a recipient who does not accept chats is unauthorized`() =
        runTest {
            val answers =
                mapOf("/api/v1/pleroma/chats/9001/messages" to MockAnswer("", status = HttpStatusCode.Forbidden))
            val (_, dm) = messages(answers)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), dm.sendChatMessage("9001", "hello"))
        }

    @Test
    fun `opening a chat posts by account id and maps the chat`() =
        runTest {
            val json =
                ApiJson
                    .parseToJsonElement(fixture("chats"))
                    .jsonArray
                    .first()
                    .toString()
            val (server, dm) =
                messages(
                    mapOf("/api/v1/pleroma/chats/by-account-id/109301234567890123" to MockAnswer(json)),
                )
            assertEquals(Outcome.Success(expectedChats.first()), dm.openChat("109301234567890123"))
            assertEquals(HttpMethod.Post, server.requests.single().method)
        }

    @Test
    fun `every chat function is refused without a request when chats are missing`() =
        runTest {
            val (server, dm) = messages(emptyMap(), Capabilities(emptySet()))
            assertEquals(refused, dm.chats(null))
            assertEquals(refused, dm.chatMessages("1", null))
            assertEquals(refused, dm.sendChatMessage("1", "hi"))
            assertEquals(refused, dm.openChat("1"))
            assertTrue(server.requests.isEmpty())
            assertNull(server.requests.firstOrNull())
        }

    private fun Map<String, MockAnswer>.withMissing(): Map<String, MockAnswer> =
        this +
            mapOf(
                "/api/v2/pleroma/chats" to MockAnswer("", status = HttpStatusCode.NotFound),
                "/api/v1/pleroma/chats" to MockAnswer("", status = HttpStatusCode.NotFound),
            )
}
