package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ChatEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ChatMessageEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ChatMappingTest {
    private val ada = "109301234567890123"

    private val seeYou =
        ChatMessage(
            id = "70002",
            chatId = "9001",
            authorId = ada,
            content = "see you at the meetup",
            createdAt = Instant.parse("2026-11-25T14:03:11Z"),
            attachment = null,
            emojis = emptyList(),
            isUnread = true,
        )

    @Test
    fun `maps the chat messages fixture`() {
        val entities = ApiJson.decodeFromString<List<ChatMessageEntity>>(Fixtures.read("api/chat-messages.json"))
        val coming =
            ChatMessage(
                id = "70001",
                chatId = "9001",
                authorId = "109301234567890456",
                content = "are you coming to the meetup? :blobcat:",
                createdAt = Instant.parse("2026-11-25T14:01:02Z"),
                attachment = null,
                emojis = listOf(CustomEmoji("blobcat", "https://wired.example/emoji/blobcat.png")),
                isUnread = false,
            )
        val venue =
            ChatMessage(
                id = "70003",
                chatId = "9001",
                authorId = ada,
                content = "",
                createdAt = Instant.parse("2026-11-25T14:04:00Z"),
                attachment =
                    MediaAttachment(
                        id = "222000000000000009",
                        type = MediaType.Image,
                        url = "https://wired.example/media/venue.jpg",
                        previewUrl = "https://wired.example/media/venue_small.jpg",
                        description = "The venue entrance.",
                        blurhash = "LEHV6nWB2yk8pyo0adR*.7kCMdnj",
                        width = null,
                        height = null,
                    ),
                emojis = emptyList(),
                isUnread = true,
            )
        assertEquals(listOf(coming, seeYou, venue), entities.map { it.toChatMessage() })
    }

    @Test
    fun `maps the chats fixture`() {
        val entities = ApiJson.decodeFromString<List<ChatEntity>>(Fixtures.read("api/chats.json"))
        val adaAuthor = sampleAda.copy(avatarUrl = "https://wired.example/avatars/ada.png")
        val bobAuthor =
            sampleBob.copy(
                handle = Handle("bob", "remote.example"),
                avatarUrl = "https://remote.example/avatars/bob.png",
            )
        val expected =
            listOf(
                Chat(
                    id = "9001",
                    participant = adaAuthor,
                    lastMessage = seeYou,
                    unreadCount = 2,
                    updatedAt = Instant.parse("2026-11-25T14:03:11Z"),
                ),
                Chat(
                    id = "9002",
                    participant = bobAuthor,
                    lastMessage = null,
                    unreadCount = 0,
                    updatedAt = Instant.parse("2026-11-24T08:00:00Z"),
                ),
            )
        assertEquals(expected, entities.map { it.toChat(SAMPLE_HOST) })
    }

    @Test
    fun `maps an unparseable update time to the epoch`() {
        val entity =
            ChatEntity(id = "1", account = AccountEntity(id = "2", username = "u", acct = "u"), updatedAt = "yesterday")
        assertEquals(Instant.fromEpochSeconds(0), entity.toChat(SAMPLE_HOST).updatedAt)
    }

    @Test
    fun `maps an unparseable message time to the epoch`() {
        val entity = ChatMessageEntity(id = "1", chatId = "2", accountId = "3", createdAt = "")
        assertEquals(Instant.fromEpochSeconds(0), entity.toChatMessage().createdAt)
    }
}
