package zone.thewired.droid.feature.admin.announcements

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.time.Instant

/** How the admin screens write a time: `2026-12-24 18:00`. */
private val TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT)

/** This moment as the admin screens write it, in [zone]. */
internal fun Instant.timeLabel(zone: ZoneId): String =
    TIME_FORMAT.format(
        java.time.Instant
            .ofEpochMilli(toEpochMilliseconds())
            .atZone(zone),
    )

/** The moment [text] (`yyyy-MM-dd HH:mm`) names in [zone], or null when it is not such a time. */
internal fun parseTimeLabel(
    text: String,
    zone: ZoneId,
): Instant? =
    try {
        val local = LocalDateTime.parse(text.trim(), TIME_FORMAT)
        Instant.fromEpochMilliseconds(local.atZone(zone).toInstant().toEpochMilli())
    } catch (ignored: DateTimeParseException) {
        null
    }
