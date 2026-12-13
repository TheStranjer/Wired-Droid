package zone.thewired.droid.feature.admin.log

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.feature.admin.R
import kotlin.time.Instant

/** The space at the sides of an entry. */
private val ENTRY_SIDE_PADDING = 16.dp

/** The space above and below an entry. */
private val ENTRY_VERTICAL_PADDING = 8.dp

/** The space between an entry's age and who did it. */
private val ACTOR_SPACING = 8.dp

/** One log entry: the server's sentence, who did it and how long ago. */
@Composable
internal fun LogEntryRow(
    entry: AdminLogEntry,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = ENTRY_SIDE_PADDING, vertical = ENTRY_VERTICAL_PADDING)
                .semantics(mergeDescendants = true) {},
    ) {
        // Plain text from the server, never rendered as HTML.
        Text(
            text = entry.message,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            RelativeTime(then = entry.time, now = now)
            entry.actor?.let { actor ->
                Text(
                    text = stringResource(R.string.admin_log_by, actor),
                    modifier = Modifier.padding(start = ACTOR_SPACING),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
