package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatMessageEntityTest {
    private val messages =
        ApiJson.decodeFromString<List<ChatMessageEntity>>(Fixtures.read("api/chat-messages.json"))

    @Test
    fun `reads a text message with a custom emoji`() {
        val message = messages[0]
        assertEquals(3, messages.size)
        assertEquals("70001", message.id)
        assertEquals("9001", message.chatId)
        assertEquals("109301234567890456", message.accountId)
        assertEquals("are you coming to the meetup? :blobcat:", message.content)
        assertEquals("2026-11-25T14:01:02.000Z", message.createdAt)
        assertNull(message.attachment)
        assertFalse(message.isUnread)
        val emoji =
            EmojiEntity(
                shortcode = "blobcat",
                url = "https://wired.example/emoji/blobcat.png",
                staticUrl = "https://wired.example/emoji/blobcat_static.png",
            )
        assertEquals(listOf(emoji), message.emojis)
    }

    @Test
    fun `reads an unread message with a missing attachment key`() {
        val message = messages[1]
        assertEquals("70002", message.id)
        assertEquals("see you at the meetup", message.content)
        assertNull(message.attachment)
        assertTrue(message.isUnread)
        assertEquals(emptyList(), message.emojis)
    }

    @Test
    fun `reads an attachment-only message with null content`() {
        val message = messages[2]
        assertEquals("70003", message.id)
        assertNull(message.content)
        assertTrue(message.isUnread)
        val attachment = assertNotNull(message.attachment)
        assertEquals("222000000000000009", attachment.id)
        assertEquals("image", attachment.type)
        assertEquals("https://wired.example/media/venue.jpg", attachment.url)
        assertEquals("The venue entrance.", attachment.description)
    }

    @Test
    fun `falls back to defaults for a message with only required keys`() {
        val json = """{"id":"1","chat_id":"2","account_id":"3","created_at":"2026-11-25T14:01:02.000Z"}"""
        val message = ApiJson.decodeFromString<ChatMessageEntity>(json)
        assertEquals(
            ChatMessageEntity(id = "1", chatId = "2", accountId = "3", createdAt = "2026-11-25T14:01:02.000Z"),
            message,
        )
        assertNull(message.content)
        assertFalse(message.isUnread)
    }
}
