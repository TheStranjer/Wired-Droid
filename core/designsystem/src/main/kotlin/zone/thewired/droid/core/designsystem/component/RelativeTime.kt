package zone.thewired.droid.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.R
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Below this, a time is shown as now. */
private val NOW_LIMIT = 5.seconds

/** Below this, a time is shown in seconds. */
private val SECONDS_LIMIT = 1.minutes

/** Below this, a time is shown in minutes. */
private val MINUTES_LIMIT = 1.hours

/** Below this, a time is shown in hours. */
private val HOURS_LIMIT = 1.days

/** Below this, a time is shown in days. */
private val DAYS_LIMIT = 7.days

/**
 * Splits the time from [then] to [now] into the coarsest unit that fits:
 * under 5 s is [TimeUnitLabel.Now], then seconds, minutes, hours and days up
 * to a week, then [TimeUnitLabel.Date]. A [then] in the future counts as now.
 */
public fun relativeTimeParts(
    then: Instant,
    now: Instant,
): RelativeTimeParts {
    val elapsed = now - then
    return when {
        elapsed < NOW_LIMIT -> RelativeTimeParts(unit = TimeUnitLabel.Now, amount = 0)
        elapsed < SECONDS_LIMIT -> RelativeTimeParts(unit = TimeUnitLabel.Seconds, amount = elapsed.inWholeSeconds)
        elapsed < MINUTES_LIMIT -> RelativeTimeParts(unit = TimeUnitLabel.Minutes, amount = elapsed.inWholeMinutes)
        elapsed < HOURS_LIMIT -> RelativeTimeParts(unit = TimeUnitLabel.Hours, amount = elapsed.inWholeHours)
        elapsed < DAYS_LIMIT -> RelativeTimeParts(unit = TimeUnitLabel.Days, amount = elapsed.inWholeDays)
        else -> RelativeTimeParts(unit = TimeUnitLabel.Date, amount = 0)
    }
}

/**
 * A short, dim timestamp such as `now`, `12m` or `3d`; after a week it shows
 * the ISO date of [then]. [now] is a parameter so the caller decides when it
 * ticks and tests stay deterministic.
 */
@Composable
public fun RelativeTime(
    then: Instant,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    val parts = relativeTimeParts(then = then, now = now)
    val amount = parts.amount.toInt()
    val text =
        when {
            parts.unit == TimeUnitLabel.Now -> stringResource(R.string.time_now)
            parts.unit == TimeUnitLabel.Seconds -> stringResource(R.string.time_seconds, amount)
            parts.unit == TimeUnitLabel.Minutes -> stringResource(R.string.time_minutes, amount)
            parts.unit == TimeUnitLabel.Hours -> stringResource(R.string.time_hours, amount)
            parts.unit == TimeUnitLabel.Days -> stringResource(R.string.time_days, amount)
            else -> then.toString().substringBefore('T')
        }
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelSmall,
    )
}
