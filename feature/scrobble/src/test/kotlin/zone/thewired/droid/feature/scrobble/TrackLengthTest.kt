package zone.thewired.droid.feature.scrobble

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrackLengthTest {
    @Test
    fun `formats minutes, and hours from an hour up`() {
        assertEquals("3:25", formatLength(205_000))
        assertEquals("1:02:03", formatLength(3_723_000))
        assertEquals("0:00", formatLength(0))
    }

    @Test
    fun `reads seconds, minutes and hours`() {
        assertEquals(205_000L, parseLength("205"))
        assertEquals(205_000L, parseLength("3:25"))
        assertEquals(3_723_000L, parseLength("1:02:03"))
    }

    @Test
    fun `reads nothing from what is not a length`() {
        listOf("", "3:75", "a:10", "1:2:3:4", "-5", "3:").forEach { text ->
            assertNull(parseLength(text), "for '$text'")
        }
    }

    @Test
    fun `accepts a blank length and rejects an unreadable one`() {
        assertTrue(isValidLength(""))
        assertTrue(isValidLength("3:25"))
        assertFalse(isValidLength("x"))
    }

    @Test
    fun `rejects a length under ten seconds`() {
        assertFalse(isValidLength("0:09"))
        assertFalse(isValidLength("9"))
        assertTrue(isValidLength("0:10"))
        assertTrue(isValidLength("10"))
        assertTrue(isValidLength("3:45"))
    }
}
