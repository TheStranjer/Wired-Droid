package zone.thewired.droid.feature.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.ServerLimits

/** Seconds in a minute. */
private const val MINUTE = 60

/** Seconds in an hour. */
private const val HOUR = 3_600

/** Seconds in a day. */
private const val DAY = 86_400

/** [seconds] as a short length of time: minutes below an hour, hours below a day, otherwise days. */
@Composable
@ReadOnlyComposable
private fun durationLabel(seconds: Int): String =
    when {
        seconds < HOUR -> stringResource(R.string.poll_duration_minutes, seconds / MINUTE)
        seconds < DAY -> stringResource(R.string.poll_duration_hours, seconds / HOUR)
        else -> stringResource(R.string.poll_duration_days, seconds / DAY)
    }

/**
 * A button showing how long the poll stays open, [durationSeconds], that opens a menu of the durations
 * [limits] allows; picking one calls [onSelect] and closes the menu.
 */
@Composable
internal fun PollDurationPicker(
    durationSeconds: Int,
    limits: ServerLimits,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        BracketButton(label = durationLabel(durationSeconds), onClick = { isOpen = true })
        WiredDropdownMenu(isExpanded = isOpen, onDismissRequest = { isOpen = false }) {
            limits.pollDurations().forEach { choice ->
                val color = if (choice == durationSeconds) WiredTheme.colors.accent else WiredTheme.colors.foreground
                val label = durationLabel(choice)
                DropdownMenuItem(
                    text = { Text(text = label, color = color, style = MaterialTheme.typography.labelLarge) },
                    onClick = {
                        isOpen = false
                        onSelect(choice)
                    },
                )
            }
        }
    }
}
