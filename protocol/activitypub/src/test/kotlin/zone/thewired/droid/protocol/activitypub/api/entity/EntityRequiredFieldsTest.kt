package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerializationException
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertFailsWith

class EntityRequiredFieldsTest {
    @Test
    fun `account and its parts reject a document without their required fields`() {
        assertRejectsEmpty<AccountEntity>()
        assertRejectsEmpty<EmojiEntity>()
        assertRejectsEmpty<FieldEntity>()
    }

    @Test
    fun `status and its parts reject a document without their required fields`() {
        assertRejectsEmpty<StatusEntity>()
        assertRejectsEmpty<MediaEntity>()
        assertRejectsEmpty<MentionEntity>()
        assertRejectsEmpty<TagEntity>()
        assertRejectsEmpty<PollEntity>()
        assertRejectsEmpty<PollOptionEntity>()
        assertRejectsEmpty<EmojiReactionEntity>()
    }

    @Test
    fun `chats reject a document without their required fields`() {
        assertRejectsEmpty<ChatEntity>()
        assertRejectsEmpty<ChatMessageEntity>()
    }

    @Test
    fun `notifications, conversations and relationships reject a document without their required fields`() {
        assertRejectsEmpty<NotificationEntity>()
        assertRejectsEmpty<ConversationEntity>()
        assertRejectsEmpty<RelationshipEntity>()
    }

    @Test
    fun `a notification without its account is rejected`() {
        val json = """{"id":"1","type":"follow","created_at":"2026-11-20T09:15:30.000Z"}"""
        assertFailsWith<SerializationException> { ApiJson.decodeFromString<NotificationEntity>(json) }
    }

    /** Fails unless decoding an empty JSON object as [T] is refused for a missing field. */
    private inline fun <reified T> assertRejectsEmpty() {
        assertFailsWith<SerializationException> { ApiJson.decodeFromString<T>("{}") }
    }
}
