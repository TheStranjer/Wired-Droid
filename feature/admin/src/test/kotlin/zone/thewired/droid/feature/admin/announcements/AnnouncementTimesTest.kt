package zone.thewired.droid.feature.admin.announcements

import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** Tests how the admin screens write and read times. */
class AnnouncementTimesTest {
    /** The zone an hour east of UTC in winter. */
    private val berlin = ZoneId.of("Europe/Berlin")

    /** A moment in winter. */
    private val moment = Instant.parse("2026-12-24T18:00:00Z")

    @Test
    fun `writes a time in the zone`() {
        assertEquals("2026-12-24 18:00", moment.timeLabel(ZoneId.of("UTC")))
        assertEquals("2026-12-24 19:00", moment.timeLabel(berlin))
    }

    @Test
    fun `reads a time in the zone`() {
        assertEquals(moment, parseTimeLabel(" 2026-12-24 19:00 ", berlin))
    }

    @Test
    fun `an unreadable time reads as null`() {
        assertNull(parseTimeLabel("tomorrow", berlin))
        assertNull(parseTimeLabel("2026-13-01 10:00", berlin))
    }
}
