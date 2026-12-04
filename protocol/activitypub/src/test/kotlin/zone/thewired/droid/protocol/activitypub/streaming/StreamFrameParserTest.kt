package zone.thewired.droid.protocol.activitypub.streaming

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ChatEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ConversationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.toChat
import zone.thewired.droid.protocol.activitypub.mapping.toConversation
import zone.thewired.droid.protocol.activitypub.mapping.toNotification
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StreamFrameParserTest {
    private val host = "example.social"

    /** A frame as the server writes it: the payload is JSON text inside a JSON string. */
    private fun frame(
        event: String,
        payload: String?,
    ): String =
        buildJsonObject {
            put("stream", buildJsonArray { add("user") })
            put("event", event)
            if (payload != null) put("payload", payload)
        }.toString()

    /** The first element of the array fixture at [path], as JSON text. */
    private fun first(path: String): String = ApiJson.parseToJsonElement(Fixtures.read(path)).jsonArray[0].toString()

    @Test
    fun `an update frame becomes a new home post`() {
        val json = Fixtures.read("api/status-plain.json")
        val expected = ApiJson.decodeFromString<StatusEntity>(json).toPost(host)
        val event = StreamFrameParser.parse(frame("update", json), host)
        assertEquals(StreamEvent.NewPost(TimelineKind.Home, expected), event)
        assertEquals("111222333444555666", expected.id)
    }

    @Test
    fun `a delete frame carries the bare post id`() {
        val event = StreamFrameParser.parse(frame("delete", "103270115826048975"), host)
        assertEquals(StreamEvent.PostDeleted("103270115826048975"), event)
    }

    @Test
    fun `a notification frame becomes a new notification`() {
        val json = first("api/notifications.json")
        val expected = ApiJson.decodeFromString<NotificationEntity>(json).toNotification(host)
        assertEquals(StreamEvent.NewNotification(expected), StreamFrameParser.parse(frame("notification", json), host))
        assertEquals("9001", expected.id)
    }

    @Test
    fun `a conversation frame becomes an updated conversation`() {
        val json = first("api/conversations.json")
        val expected = ApiJson.decodeFromString<ConversationEntity>(json).toConversation(host)
        val event = StreamFrameParser.parse(frame("conversation", json), host)
        assertEquals(StreamEvent.ConversationUpdated(expected), event)
        assertEquals("301", expected.id)
    }

    @Test
    fun `a chat update frame becomes an updated chat`() {
        val json = first("api/chats.json")
        val expected = ApiJson.decodeFromString<ChatEntity>(json).toChat(host)
        val event = StreamFrameParser.parse(frame("pleroma:chat_update", json), host)
        assertEquals(StreamEvent.ChatUpdated(expected), event)
        assertEquals("9001", expected.id)
    }

    @Test
    fun `the payload is decoded twice`() {
        val text = frame("update", Fixtures.read("api/status-plain.json"))
        val payload = ApiJson.parseToJsonElement(text).jsonObject.getValue("payload")
        assertEquals(true, payload is JsonPrimitive && payload.isString)
        assertEquals(true, StreamFrameParser.parse(text, host) is StreamEvent.NewPost)
    }

    @Test
    fun `an edit frame becomes an edited post`() {
        val json = Fixtures.read("api/status-plain.json")
        val expected = ApiJson.decodeFromString<StatusEntity>(json).toPost(host)
        val event = StreamFrameParser.parse(frame("status.update", json), host)
        assertEquals(StreamEvent.PostEdited(expected), event)
    }

    @Test
    fun `an edit frame with a bad payload yields nothing`() {
        assertNull(StreamFrameParser.parse(frame("status.update", "{}"), host))
    }

    @Test
    fun `an unknown event is ignored`() {
        assertNull(StreamFrameParser.parse(frame("announcement", Fixtures.read("api/status-plain.json")), host))
        assertNull(StreamFrameParser.parse(frame("filters_changed", "{}"), host))
    }

    @Test
    fun `a frame without a payload or an event is ignored`() {
        assertNull(StreamFrameParser.parse(frame("update", null), host))
        assertNull(StreamFrameParser.parse("""{"stream":["user"],"payload":"1"}""", host))
        assertNull(StreamFrameParser.parse("""{"event":"delete","payload":null}""", host))
    }

    @Test
    fun `garbage never throws`() {
        assertNull(StreamFrameParser.parse("", host))
        assertNull(StreamFrameParser.parse("not json", host))
        assertNull(StreamFrameParser.parse("[1,2]", host))
        assertNull(StreamFrameParser.parse("""{"event":{"a":1},"payload":"x"}""", host))
        assertNull(StreamFrameParser.parse(frame("update", "not json"), host))
        assertNull(StreamFrameParser.parse(frame("notification", "[]"), host))
    }
}
