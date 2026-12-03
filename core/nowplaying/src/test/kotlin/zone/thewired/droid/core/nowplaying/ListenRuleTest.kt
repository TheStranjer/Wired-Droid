package zone.thewired.droid.core.nowplaying

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** When [ListenRule] counts a play, and when [isSamePlayAs] sees one play. */
class ListenRuleTest {
    @Test
    fun `the threshold is half the length, at most four minutes`() {
        assertEquals(100_000L, ListenRule.thresholdMillis(200_000))
        assertEquals(240_000L, ListenRule.thresholdMillis(600_000))
        assertEquals(15_000L, ListenRule.thresholdMillis(30_001))
    }

    @Test
    fun `a track of 30 seconds or less has no threshold`() {
        assertNull(ListenRule.thresholdMillis(30_000))
    }

    @Test
    fun `an unknown length waits four minutes`() {
        assertEquals(240_000L, ListenRule.thresholdMillis(null))
        assertEquals(240_000L, ListenRule.thresholdMillis(0))
        assertEquals(240_000L, ListenRule.thresholdMillis(-1))
    }

    @Test
    fun `only an unknown length of 30 seconds or more counts at the end`() {
        assertTrue(ListenRule.countsAtEnd(null, 30_000))
        assertTrue(ListenRule.countsAtEnd(0, 30_000))
        assertFalse(ListenRule.countsAtEnd(null, 29_999))
        assertFalse(ListenRule.countsAtEnd(200_000, 150_000))
    }

    @Test
    fun `the same title, artist and album are the same play whatever the length`() {
        val track = RawTrack(title = "Duvet", artist = "bôa", album = "Twilight", lengthMillis = 200_000)

        assertTrue(track.isSamePlayAs(track.copy(lengthMillis = 210_000)))
        assertFalse(track.isSamePlayAs(track.copy(album = "Other")))
        assertFalse(track.isSamePlayAs(track.copy(artist = "Other")))
        assertFalse(track.isSamePlayAs(track.copy(title = "Other")))
    }
}
