package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ContextEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class ContextMappingTest {
    private val focus = sampleCompilersPost()

    @Test
    fun `maps the context fixture around the focus post`() {
        val entity = ApiJson.decodeFromString<ContextEntity>(Fixtures.read("api/context.json"))
        val start =
            samplePost(
                id = "111000000000000010",
                url = "https://wired.example/@ada/111000000000000010",
                author = sampleAda,
                createdAt = "2026-11-27T09:00:00Z",
                content = "<p>Thread start: what is your favourite parser?</p>",
            ).copy(repliesCount = 1)
        val answer =
            samplePost(
                id = "111000000000000011",
                url = "https://social.example/@bob/111000000000000011",
                author = sampleBob,
                createdAt = "2026-11-27T09:05:00Z",
                content = "<p>Recursive descent, always.</p>",
            ).copy(replyToId = "111000000000000010", repliesCount = 1)
        val reply =
            samplePost(
                id = "111000000000000012",
                url = "https://social.example/@grace/111000000000000012",
                author = sampleGrace,
                createdAt = "2026-11-27T09:10:00Z",
                content = "<p>Parser combinators, fight me.</p>",
            ).copy(replyToId = "111000000000000011")
        assertEquals(
            PostThread(ancestors = listOf(start, answer), focus = focus, descendants = listOf(reply)),
            entity.toThread(focus, SAMPLE_HOST),
        )
    }

    @Test
    fun `maps an empty context to a thread of only the focus`() {
        val entity = ApiJson.decodeFromString<ContextEntity>("{}")
        assertEquals(PostThread(emptyList(), focus, emptyList()), entity.toThread(focus, SAMPLE_HOST))
    }
}
