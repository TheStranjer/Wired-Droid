package zone.thewired.droid.protocol.activitypub.mapping

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class TimesTest {
    @Test
    fun `parses an ISO time with a Z suffix`() {
        assertEquals(Instant.fromEpochSeconds(1_700_000_000), parseInstantOrNull("2023-11-14T22:13:20.000Z"))
    }

    @Test
    fun `parses an ISO time with an offset`() {
        assertEquals(Instant.parse("2024-03-01T12:30:00Z"), parseInstantOrNull("2024-03-01T12:30:00.000+00:00"))
    }

    @Test
    fun `maps null blank and unparseable text to null`() {
        assertNull(parseInstantOrNull(null))
        assertNull(parseInstantOrNull(""))
        assertNull(parseInstantOrNull("   "))
        assertNull(parseInstantOrNull("yesterday"))
    }

    @Test
    fun `falls back to the epoch for a required time`() {
        val epoch = Instant.fromEpochSeconds(0)
        assertEquals(epoch, parseInstantOrEpoch(null))
        assertEquals(epoch, parseInstantOrEpoch(""))
        assertEquals(epoch, parseInstantOrEpoch("not a time"))
        assertEquals(Instant.parse("2026-11-20T09:15:30Z"), parseInstantOrEpoch("2026-11-20T09:15:30.000Z"))
    }

    @Test
    fun `treats blank text as null`() {
        assertNull(null.nullIfBlank())
        assertNull(" ".nullIfBlank())
        assertEquals("x", "x".nullIfBlank())
    }
}
