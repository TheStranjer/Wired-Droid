package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.protocol.activitypub.api.entity.EmojiEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class EmojiMappingTest {
    @Test
    fun `maps the shortcode, url, category and picker flag`() {
        val entity = EmojiEntity(shortcode = "a", url = "u", category = "pack", isVisibleInPicker = false)

        assertEquals(
            CustomEmoji(shortcode = "a", url = "u", category = "pack", isVisibleInPicker = false),
            entity.toCustomEmoji(),
        )
    }

    @Test
    fun `a blank or missing category becomes null`() {
        assertEquals(null, EmojiEntity(shortcode = "a", url = "u", category = "  ").toCustomEmoji().category)
        assertEquals(null, EmojiEntity(shortcode = "a", url = "u", category = "").toCustomEmoji().category)
        assertEquals(null, EmojiEntity(shortcode = "a", url = "u").toCustomEmoji().category)
    }

    @Test
    fun `a remote emoji keeps its domain`() {
        val entity = EmojiEntity(shortcode = "a", url = "u", domain = "other.example")

        assertEquals("other.example", entity.toCustomEmoji().domain)
    }

    @Test
    fun `a blank domain counts as local`() {
        assertEquals(null, EmojiEntity(shortcode = "a", url = "u", domain = " ").toCustomEmoji().domain)
        assertEquals(null, EmojiEntity(shortcode = "a", url = "u").toCustomEmoji().domain)
    }

    @Test
    fun `an emoji is offered in pickers unless the server says otherwise`() {
        assertEquals(true, EmojiEntity(shortcode = "a", url = "u").toCustomEmoji().isVisibleInPicker)
    }
}
