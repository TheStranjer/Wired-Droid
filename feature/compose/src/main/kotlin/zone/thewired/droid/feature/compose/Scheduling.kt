package zone.thewired.droid.feature.compose

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How far ahead a post must be scheduled; servers refuse less than 5 minutes, this leaves room to finish. */
internal val MIN_SCHEDULE_LEAD: Duration = 10.minutes

/** The seconds in a minute, to round up to whole minutes. */
private const val SECONDS_PER_MINUTE = 60L

/** The milliseconds in a day, as a date picker counts days. */
private const val MILLIS_PER_DAY = 86_400_000L

/** How a schedule is written: `2026-12-05 10:00`. */
private val SCHEDULE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT)

/** The earliest time a post may be scheduled for at [now]: [MIN_SCHEDULE_LEAD] later, rounded up to the next minute. */
internal fun earliestSchedule(now: Instant): Instant {
    val seconds = (now + MIN_SCHEDULE_LEAD).epochSeconds
    val wholeMinutes = Math.floorDiv(seconds + SECONDS_PER_MINUTE, SECONDS_PER_MINUTE)
    return Instant.fromEpochSeconds(wholeMinutes * SECONDS_PER_MINUTE)
}

/** The moment at [hour]:[minute] in [zone] on the day a date picker reports as [dateMillis] (UTC midnight). */
internal fun scheduleAt(
    dateMillis: Long,
    hour: Int,
    minute: Int,
    zone: ZoneId,
): Instant {
    val date = LocalDate.ofEpochDay(Math.floorDiv(dateMillis, MILLIS_PER_DAY))
    val epochMillis =
        date
            .atTime(LocalTime.of(hour, minute))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    return Instant.fromEpochMilliseconds(epochMillis)
}

/** The date and time of this moment in [zone]. */
internal fun Instant.zoned(zone: ZoneId): ZonedDateTime =
    java.time.Instant
        .ofEpochMilli(toEpochMilliseconds())
        .atZone(zone)

/** The date-picker value (UTC midnight) of the day this moment falls on in [zone]. */
internal fun Instant.pickerDate(zone: ZoneId): Long = zoned(zone).toLocalDate().toEpochDay() * MILLIS_PER_DAY

/** This moment as the composer shows a schedule: `2026-12-05 10:00` in [zone]. */
internal fun Instant.scheduleLabel(zone: ZoneId): String = SCHEDULE_FORMAT.format(zoned(zone))
