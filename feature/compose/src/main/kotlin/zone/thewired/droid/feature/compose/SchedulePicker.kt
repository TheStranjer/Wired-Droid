package zone.thewired.droid.feature.compose

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.time.Instant

/** Which picker the schedule button has open. */
private enum class ScheduleStep {
    /** The day is being picked. */
    Date,

    /** The time of that day is being picked. */
    Time,
}

/**
 * The schedule button, active while [isScheduled], and the pickers it opens: first the day, then the time in
 * [zone], both starting at the earliest time allowed at [now]. [onPick] gets the picked moment.
 */
@Composable
internal fun ScheduleTool(
    isScheduled: Boolean,
    now: Instant,
    zone: ZoneId,
    onPick: (Instant) -> Unit,
    modifier: Modifier = Modifier,
) {
    var stepName by rememberSaveable { mutableStateOf<String?>(null) }
    var dateMillis by rememberSaveable { mutableLongStateOf(0L) }
    val earliest = earliestSchedule(now)
    val close: () -> Unit = { stepName = null }
    GlyphButton(
        glyph = Glyph.Hourglass,
        label = stringResource(R.string.compose_schedule),
        onClick = { stepName = ScheduleStep.Date.name },
        modifier = modifier,
        isActive = isScheduled,
    )
    // Looked up by name at run time: comparing against `Date.name` would be folded to a constant, so the
    // enum would never load and its entries would never run.
    val step = stepName?.let(ScheduleStep::valueOf)
    if (step == ScheduleStep.Date) {
        ScheduleDateDialog(
            firstDay = earliest.pickerDate(zone),
            onNext = { picked ->
                dateMillis = picked
                stepName = ScheduleStep.Time.name
            },
            onDismiss = close,
        )
    }
    if (step == ScheduleStep.Time) {
        ScheduleTimeDialog(
            initial = earliest.zoned(zone),
            onSet = { hour, minute ->
                onPick(scheduleAt(dateMillis = dateMillis, hour = hour, minute = minute, zone = zone))
                close()
            },
            onDismiss = close,
        )
    }
}

/** The line that says the post goes out [at] that moment in [zone], with a button that runs [onClear]. */
@Composable
internal fun ScheduleLine(
    at: Instant,
    zone: ZoneId,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.compose_scheduled_for, at.scheduleLabel(zone)),
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelLarge,
        )
        BracketButton(label = stringResource(R.string.compose_schedule_clear), onClick = onClear)
    }
}

/**
 * The dialog that picks the day, as a date picker's UTC midnight; days before [firstDay] cannot be picked.
 * [onNext] gets the picked day and [onDismiss] closes without one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleDateDialog(
    firstDay: Long,
    onNext: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectable =
        remember(firstDay) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= firstDay
            }
        }
    val state = rememberDatePickerState(initialSelectedDateMillis = firstDay, selectableDates = selectable)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.compose_schedule_next),
                onClick = { state.selectedDateMillis?.let(onNext) },
                enabled = state.selectedDateMillis != null,
            )
        },
        dismissButton = {
            BracketButton(label = stringResource(R.string.compose_schedule_cancel), onClick = onDismiss)
        },
    ) {
        DatePicker(state = state)
    }
}

/**
 * The dialog that picks the time of day on a 24-hour clock, starting at the time of [initial]. [onSet] gets
 * the hour and minute and [onDismiss] closes without them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTimeDialog(
    initial: ZonedDateTime,
    onSet: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state =
        rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.compose_schedule_set),
                onClick = { onSet(state.hour, state.minute) },
            )
        },
        dismissButton = {
            BracketButton(label = stringResource(R.string.compose_schedule_cancel), onClick = onDismiss)
        },
        text = { TimePicker(state = state) },
    )
}
