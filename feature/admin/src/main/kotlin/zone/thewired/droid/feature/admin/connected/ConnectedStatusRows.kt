package zone.thewired.droid.feature.admin.connected

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R
import zone.thewired.droid.feature.admin.announcements.timeLabel
import java.text.NumberFormat
import java.time.ZoneOffset
import kotlin.time.Instant

/** The space beside a group's heading and its rows. */
private val SIDE_PADDING = 16.dp

/** The space between a row's label and its value. */
private val COLUMN_GAP = 12.dp

/** The smallest a row is. */
private val MIN_ROW_HEIGHT = 48.dp

/** The heading [title] of one group. */
@Composable
internal fun GroupHeader(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
) {
    PromptHeader(title = stringResource(title), modifier = modifier.padding(horizontal = SIDE_PADDING))
}

/** One thing the server reports: what it is, then its value, heard as one. */
@Composable
internal fun StatusRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_ROW_HEIGHT)
                .padding(horizontal = SIDE_PADDING)
                .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        // A value can be a whole sentence, so it takes half the row and wraps there.
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            color = if (isError) WiredTheme.colors.error else WiredTheme.colors.accent,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

/** "yes" when [isSet], "no" otherwise. */
@Composable
@ReadOnlyComposable
internal fun yesNo(isSet: Boolean): String =
    stringResource(if (isSet) R.string.admin_connected_yes else R.string.admin_connected_no)

/** The moment [time] in UTC, saying so. */
@Composable
internal fun utcLabel(time: Instant): String =
    stringResource(R.string.admin_connected_time_utc, time.timeLabel(ZoneOffset.UTC))

/** This number with its digits grouped. */
internal fun Long.grouped(): String = NumberFormat.getIntegerInstance().format(this)
