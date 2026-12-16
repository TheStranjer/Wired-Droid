package zone.thewired.droid.core.emoji

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The catalog read from the bundled data. */
class EmojiCatalogTest {
    private val catalog = EmojiCatalog.shared

    private fun find(emoji: String): UnicodeEmoji = catalog.all.first { it.emoji == emoji }

    private fun found(query: String): List<String> = catalog.search(query).map { it.emoji }

    @Test
    fun `holds every standard emoji`() {
        assertTrue(catalog.all.size >= 1900)
        assertTrue(catalog.all.none { it.emoji.isBlank() || it.name.isBlank() })
    }

    @Test
    fun `leaves out the components and regional indicators`() {
        assertTrue(catalog.all.none { it.emoji == "🏻" })
        assertTrue(catalog.all.none { it.emoji == "🇦" })
    }

    @Test
    fun `keeps the standard order`() {
        assertEquals("😀", catalog.all.first().emoji)
    }

    @Test
    fun `wheel finds the wheel first and the wheel of dharma and the ferris wheel`() {
        val wheels = found("wheel")

        assertEquals("🛞", wheels.first())
        assertContains(wheels, "☸️")
        assertContains(wheels, "🎡")
    }

    @Test
    fun `a shortcode finds its emoji with or without colons`() {
        assertEquals("👍", found(":thumbsup:").first())
        assertEquals("👍", found("thumbsup").first())
    }

    @Test
    fun `a keyword finds its emoji`() {
        assertContains(found("bye"), "👋")
    }

    @Test
    fun `search ignores case`() {
        assertEquals(found("wheel"), found("WHEEL"))
    }

    @Test
    fun `a blank query finds nothing`() {
        assertTrue(found("  ").isEmpty())
    }

    @Test
    fun `waving hand has five skin tones`() {
        val tones = find("👋").skinTones

        assertEquals(5, tones.size)
        assertEquals("👋🏻", tones.first())
    }

    @Test
    fun `every emoji has five skin tones or none`() {
        assertEquals(setOf(0, 5), catalog.all.map { it.skinTones.size }.toSet())
    }

    @Test
    fun `flags are in the flags group`() {
        assertEquals(EmojiGroup.Flags, find("🇯🇵").group)
    }
}
