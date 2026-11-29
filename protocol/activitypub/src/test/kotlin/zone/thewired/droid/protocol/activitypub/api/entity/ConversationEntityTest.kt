package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConversationEntityTest {
    private val conversations =
        ApiJson.decodeFromString<List<ConversationEntity>>(Fixtures.read("api/conversations.json"))

    @Test
    fun `reads an unread conversation with two accounts and a direct last status`() {
        val conversation = conversations[0]
        assertEquals("301", conversation.id)
        assertTrue(conversation.isUnread)
        assertEquals(listOf("bob", "grace"), conversation.accounts.map { it.username })
        val last = assertNotNull(conversation.lastStatus)
        assertEquals("111333444555666777", last.id)
        assertEquals("direct", last.visibility)
        assertEquals("<p>Lunch on Friday?</p>", last.content)
    }

    @Test
    fun `reads a read conversation with a null last status`() {
        val conversation = conversations[1]
        assertEquals("302", conversation.id)
        assertFalse(conversation.isUnread)
        assertEquals(1, conversation.accounts.size)
        assertNull(conversation.lastStatus)
    }

    @Test
    fun `falls back to defaults for a conversation with only an id`() {
        val bare = ApiJson.decodeFromString<ConversationEntity>("""{"id":"1"}""")
        assertEquals(ConversationEntity(id = "1"), bare)
        assertEquals(emptyList(), bare.accounts)
        assertNull(bare.lastStatus)
        assertFalse(bare.isUnread)
    }
}
