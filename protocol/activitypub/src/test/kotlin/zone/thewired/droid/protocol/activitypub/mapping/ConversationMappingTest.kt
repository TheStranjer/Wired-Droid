package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ConversationEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class ConversationMappingTest {
    @Test
    fun `maps the conversations fixture`() {
        val entities = ApiJson.decodeFromString<List<ConversationEntity>>(Fixtures.read("api/conversations.json"))
        val lastPost =
            samplePost(
                id = "111333444555666777",
                url = "https://social.example/@bob/111333444555666777",
                author = sampleBob,
                createdAt = "2026-11-26T08:00:00Z",
                content = "<p>Lunch on Friday?</p>",
                visibility = Visibility.Direct,
            ).copy(mentions = listOf(Handle("ada", SAMPLE_HOST), Handle("grace", "social.example")))
        val expected =
            listOf(
                ConversationSummary(
                    id = "301",
                    participants = listOf(sampleBob, sampleGrace),
                    lastPost = lastPost,
                    isUnread = true,
                ),
                ConversationSummary(
                    id = "302",
                    participants = listOf(sampleGrace),
                    lastPost = null,
                    isUnread = false,
                ),
            )
        assertEquals(expected, entities.map { it.toConversation(SAMPLE_HOST) })
    }

    @Test
    fun `maps an empty conversation`() {
        assertEquals(
            ConversationSummary(id = "1", participants = emptyList(), lastPost = null, isUnread = false),
            ConversationEntity(id = "1").toConversation(SAMPLE_HOST),
        )
    }
}
