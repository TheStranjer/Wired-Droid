package zone.thewired.droid.feature.compose

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The time maths of scheduling a post. */
class SchedulingTest {
    private val utc = ZoneId.of("UTC")
    private val berlin = ZoneId.of("Europe/Berlin")
    private val december5 = LocalDate.of(2026, 12, 5).toEpochDay() * 86_400_000L

    @Test
    fun `the earliest time is ten minutes ahead, rounded up to the next minute`() {
        assertEquals(
            Instant.parse("2026-12-04T12:11:00Z"),
            earliestSchedule(Instant.parse("2026-12-04T12:00:00Z")),
        )
        assertEquals(
            Instant.parse("2026-12-04T12:11:00Z"),
            earliestSchedule(Instant.parse("2026-12-04T12:00:30Z")),
        )
        assertEquals(
            Instant.parse("2026-12-04T13:10:00Z"),
            earliestSchedule(Instant.parse("2026-12-04T12:59:59.5Z")),
        )
    }

    @Test
    fun `a picked day and time are read in the zone`() {
        assertEquals(
            Instant.parse("2026-12-05T10:00:00Z"),
            scheduleAt(dateMillis = december5, hour = 10, minute = 0, zone = utc),
        )
        assertEquals(
            Instant.parse("2026-12-05T09:00:00Z"),
            scheduleAt(dateMillis = december5, hour = 10, minute = 0, zone = berlin),
        )
    }

    @Test
    fun `the date picker's day is the day in the zone`() {
        val lateEvening = Instant.parse("2026-12-04T23:30:00Z")
        assertEquals(LocalDate.of(2026, 12, 4).toEpochDay() * 86_400_000L, lateEvening.pickerDate(utc))
        assertEquals(december5, lateEvening.pickerDate(berlin))
    }

    @Test
    fun `a schedule is written in the zone`() {
        val at = Instant.parse("2026-12-05T10:00:00Z")
        assertEquals("2026-12-05 10:00", at.scheduleLabel(utc))
        assertEquals("2026-12-05 11:00", at.scheduleLabel(berlin))
    }
}
