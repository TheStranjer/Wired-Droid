package zone.thewired.droid.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RelativeTimePartsTest {
    private val now = Instant.fromEpochSeconds(1_800_000_000)

    private fun partsAgo(elapsed: Duration): RelativeTimeParts = relativeTimeParts(then = now - elapsed, now = now)

    @Test
    fun `under five seconds is now`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Now, 0), partsAgo(4.seconds))
    }

    @Test
    fun `five seconds is shown in seconds`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Seconds, 5), partsAgo(5.seconds))
    }

    @Test
    fun `fifty nine seconds is still seconds`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Seconds, 59), partsAgo(59.seconds))
    }

    @Test
    fun `sixty seconds is one minute`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Minutes, 1), partsAgo(60.seconds))
    }

    @Test
    fun `fifty nine minutes is still minutes`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Minutes, 59), partsAgo(59.minutes))
    }

    @Test
    fun `sixty minutes is one hour`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Hours, 1), partsAgo(60.minutes))
    }

    @Test
    fun `twenty three hours is still hours`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Hours, 23), partsAgo(23.hours))
    }

    @Test
    fun `twenty four hours is one day`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Days, 1), partsAgo(24.hours))
    }

    @Test
    fun `six days is still days`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Days, 6), partsAgo(6.days))
    }

    @Test
    fun `seven days switches to the date`() {
        assertEquals(TimeUnitLabel.Date, partsAgo(7.days).unit)
    }

    @Test
    fun `a time in the future counts as now`() {
        assertEquals(RelativeTimeParts(TimeUnitLabel.Now, 0), partsAgo((-3).hours))
    }
}
