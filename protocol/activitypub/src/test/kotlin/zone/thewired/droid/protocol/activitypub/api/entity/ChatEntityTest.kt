package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ChatEntityTest {
    private val chats = ApiJson.decodeFromString<List<ChatEntity>>(Fixtures.read("api/chats.json"))

    @Test
    fun `reads a chat with unread messages and a last message`() {
        val chat = chats[0]
        assertEquals(2, chats.size)
        assertEquals("9001", chat.id)
        assertEquals("ada", chat.account.username)
        assertEquals("109301234567890123", chat.account.id)
        assertEquals(2, chat.unread)
        assertEquals("2026-11-25T14:03:11.000Z", chat.updatedAt)
        val last = assertNotNull(chat.lastMessage)
        assertEquals("70002", last.id)
        assertEquals("9001", last.chatId)
        assertEquals("see you at the meetup", last.content)
    }

    @Test
    fun `reads a chat without a last message`() {
        val chat = chats[1]
        assertEquals("9002", chat.id)
        assertEquals("bob@remote.example", chat.account.acct)
        assertEquals(0, chat.unread)
        assertEquals("2026-11-24T08:00:00.000Z", chat.updatedAt)
        assertNull(chat.lastMessage)
    }

    @Test
    fun `falls back to defaults for a chat with only required keys`() {
        val json =
            """{"id":"1","account":{"id":"2","username":"u","acct":"u"},"updated_at":"2026-11-24T08:00:00.000Z"}"""
        val chat = ApiJson.decodeFromString<ChatEntity>(json)
        assertEquals(0, chat.unread)
        assertNull(chat.lastMessage)
    }
}
