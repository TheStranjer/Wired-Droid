package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NotificationEntityTest {
    private val notifications =
        ApiJson.decodeFromString<List<NotificationEntity>>(Fixtures.read("api/notifications.json"))

    @Test
    fun `reads the five notification types in order`() {
        assertEquals(
            listOf("mention", "reblog", "favourite", "follow", "pleroma:emoji_reaction"),
            notifications.map { it.type },
        )
        assertEquals(listOf("9001", "9002", "9003", "9004", "9005"), notifications.map { it.id })
    }

    @Test
    fun `reads a mention with its status and sender`() {
        val mention = notifications[0]
        assertEquals("2026-11-25T10:00:00.000Z", mention.createdAt)
        assertEquals("bob@social.example", mention.account.acct)
        val status = assertNotNull(mention.status)
        assertEquals("111000000000000001", status.id)
        assertEquals("<p>@ada the build is green again</p>", status.content)
        assertEquals("ada", status.mentions.single().username)
        assertNull(mention.emoji)
        assertNull(mention.emojiUrl)
    }

    @Test
    fun `reads boosts and favourites of the same status`() {
        assertEquals("grace", notifications[1].account.username)
        assertEquals("111222333444555666", notifications[1].status?.id)
        assertEquals("bob", notifications[2].account.username)
        assertEquals("111222333444555666", notifications[2].status?.id)
    }

    @Test
    fun `reads a follow without a status`() {
        val follow = notifications[3]
        assertEquals("grace", follow.account.username)
        assertNull(follow.status)
    }

    @Test
    fun `reads the reaction emoji of an emoji reaction`() {
        val reaction = notifications[4]
        assertEquals("🔥", reaction.emoji)
        assertNull(reaction.emojiUrl)
        assertEquals("111222333444555666", reaction.status?.id)
    }

    @Test
    fun `reads the url of a custom reaction emoji`() {
        val head = """{"id":"1","type":"pleroma:emoji_reaction","created_at":"2026-11-25T10:20:00.000Z","""
        val account = """"account":{"id":"2","username":"u","acct":"u"},"""
        val emoji = """"emoji":":blobcat:","emoji_url":"https://x.test/blobcat.png"}"""
        val json = head + account + emoji
        val reaction = ApiJson.decodeFromString<NotificationEntity>(json)
        assertEquals(":blobcat:", reaction.emoji)
        assertEquals("https://x.test/blobcat.png", reaction.emojiUrl)
    }
}
