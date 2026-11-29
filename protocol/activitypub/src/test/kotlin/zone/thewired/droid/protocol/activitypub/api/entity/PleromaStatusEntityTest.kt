package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PleromaStatusEntityTest {
    private fun status(name: String): StatusEntity =
        ApiJson.decodeFromString<StatusEntity>(Fixtures.read("api/$name.json"))

    @Test
    fun `reads emoji reactions from the pleroma block`() {
        val pleroma = assertNotNull(status("status-reactions").pleroma)
        assertTrue(pleroma.isLocal)
        val fire = EmojiReactionEntity(name = "🔥", count = 3, isMine = true)
        val custom =
            EmojiReactionEntity(
                name = "blobcat",
                count = 1,
                isMine = false,
                url = "https://wired.example/emoji/blobcat.png",
            )
        assertEquals(listOf(fire, custom), pleroma.emojiReactions)
        assertNull(pleroma.emojiReactions[0].url)
    }

    @Test
    fun `leaves pleroma null on a status without the block`() {
        assertNull(status("status-plain").pleroma)
    }

    @Test
    fun `defaults a pleroma block without keys`() {
        val pleroma = ApiJson.decodeFromString<PleromaStatusEntity>("{}")
        assertEquals(emptyList(), pleroma.emojiReactions)
        assertFalse(pleroma.isLocal)
    }

    @Test
    fun `defaults a reaction with only a name`() {
        val reaction = ApiJson.decodeFromString<EmojiReactionEntity>("""{"name":"👍"}""")
        assertEquals(EmojiReactionEntity(name = "👍"), reaction)
        assertEquals(0, reaction.count)
        assertFalse(reaction.isMine)
        assertNull(reaction.url)
    }
}
