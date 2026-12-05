package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimelineKeyOrderTest {
    @Test
    fun `a longer id is newer`() {
        assertTrue(TimelineKeyOrder.compare("100", "99") > 0)
        assertTrue(TimelineKeyOrder.compare("99", "100") < 0)
    }

    @Test
    fun `ids of one length compare character by character`() {
        assertTrue(TimelineKeyOrder.compare("113", "112") > 0)
        assertEquals(0, TimelineKeyOrder.compare("113", "113"))
    }

    @Test
    fun `fixed width flake ids compare by their characters`() {
        val older = "AoXk3b9ZQw1c2d3eaa"
        val newer = "AoXk4a0ZQw1c2d3eaa"
        assertEquals(listOf(older, newer), listOf(newer, older).sortedWith(TimelineKeyOrder))
    }

    @Test
    fun `anything is newer than nothing`() {
        assertTrue(TimelineKeyOrder.isNewer(key = "1", than = null))
        assertTrue(TimelineKeyOrder.isNewer(key = "2", than = "1"))
        assertFalse(TimelineKeyOrder.isNewer(key = "1", than = "1"))
        assertFalse(TimelineKeyOrder.isNewer(key = "1", than = "2"))
    }
}
