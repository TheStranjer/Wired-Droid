package zone.thewired.droid.feature.compose

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShortcodeQueryTest {
    private fun query(
        text: String,
        cursor: Int = text.length,
    ): ShortcodeQuery? = shortcodeQuery(text, cursor)

    @Test
    fun `finds the fragment being typed`() {
        assertEquals(ShortcodeQuery("wir", 3), query("hi :wir"))
    }

    @Test
    fun `needs two characters`() {
        assertNull(query("hi :w"))
    }

    @Test
    fun `needs whitespace before the colon`() {
        assertNull(query("a:wir"))
    }

    @Test
    fun `finds a fragment at the start of the text`() {
        assertEquals(ShortcodeQuery("wir", 0), query(":wir"))
    }

    @Test
    fun `ignores a fragment followed by more words`() {
        assertNull(query("hi :wir there"))
    }

    @Test
    fun `reads only the text before the cursor`() {
        assertEquals(ShortcodeQuery("wi", 3), query("hi :wir", cursor = 6))
    }
}
