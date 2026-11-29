package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals

class ContextEntityTest {
    @Test
    fun `reads two ancestors and one descendant`() {
        val context = ApiJson.decodeFromString<ContextEntity>(Fixtures.read("api/context.json"))
        assertEquals(listOf("111000000000000010", "111000000000000011"), context.ancestors.map { it.id })
        assertEquals(listOf("ada", "bob"), context.ancestors.map { it.account.username })
        assertEquals("111000000000000010", context.ancestors[1].inReplyToId)
        val descendant = context.descendants.single()
        assertEquals("111000000000000012", descendant.id)
        assertEquals("grace", descendant.account.username)
        assertEquals("111000000000000011", descendant.inReplyToId)
        assertEquals("<p>Parser combinators, fight me.</p>", descendant.content)
    }

    @Test
    fun `decodes an empty object as an empty thread`() {
        val context = ApiJson.decodeFromString<ContextEntity>("{}")
        assertEquals(emptyList(), context.ancestors)
        assertEquals(emptyList(), context.descendants)
    }
}
