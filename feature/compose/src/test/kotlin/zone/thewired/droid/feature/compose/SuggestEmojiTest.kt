package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals

class SuggestEmojiTest {
    private fun emoji(
        shortcode: String,
        isVisibleInPicker: Boolean = true,
    ) = CustomEmoji(shortcode = shortcode, url = "https://x.test/$shortcode.png", isVisibleInPicker = isVisibleInPicker)

    @Test
    fun `lists prefix matches before other matches in server order`() {
        val emojis = listOf(emoji("bigwir"), emoji("wirebird"), emoji("cat"), emoji("wiredcat"))

        assertEquals(
            listOf("wirebird", "wiredcat", "bigwir"),
            suggestEmoji(emojis, "wir").map { it.shortcode },
        )
    }

    @Test
    fun `ignores case`() {
        assertEquals(listOf("WiredCat"), suggestEmoji(listOf(emoji("WiredCat")), "WIR").map { it.shortcode })
    }

    @Test
    fun `skips emoji hidden from pickers`() {
        assertEquals(emptyList(), suggestEmoji(listOf(emoji("wiredcat", isVisibleInPicker = false)), "wir"))
    }

    @Test
    fun `respects the limit`() {
        val emojis = (1..10).map { emoji("wir$it") }

        assertEquals(8, suggestEmoji(emojis, "wir").size)
        assertEquals(2, suggestEmoji(emojis, "wir", limit = 2).size)
    }
}
