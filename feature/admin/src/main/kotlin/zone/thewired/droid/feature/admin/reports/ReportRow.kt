package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.feature.admin.R

/** The smallest a row is, so it is always big enough to tap. */
private val MIN_ROW_HEIGHT = 48.dp

/** The space at the sides of a row. */
private val ROW_SIDE_PADDING = 16.dp

/** The space above and below a row. */
private val ROW_END_PADDING = 8.dp

/** How many lines of the reporter's comment a row shows. */
private const val COMMENT_LINES = 2

/**
 * One report in the list: the reported account's handle and state tag, who reported it, the reporter's comment
 * (two lines at most) and how many posts it names. The whole row is one button that opens the report.
 */
@Composable
internal fun ReportRow(
    report: AdminReport,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val handle =
        report.target.author.handle
            .toString()
    val openLabel = stringResource(R.string.admin_reports_open, handle)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_ROW_HEIGHT)
                .clickable(onClickLabel = openLabel, onClick = onOpen)
                .padding(horizontal = ROW_SIDE_PADDING, vertical = ROW_END_PADDING),
    ) {
        Row {
            Text(
                text = handle,
                modifier = Modifier.weight(1f),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(report.state.labelRes()),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Text(
            text =
                stringResource(
                    R.string.admin_reports_by,
                    report.reporter.author.handle
                        .toString(),
                ),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
        // The reporter's words are plain text, never markup.
        if (report.comment.isNotBlank()) {
            Text(
                text = report.comment,
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = COMMENT_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text =
                pluralStringResource(
                    id = R.plurals.admin_reports_posts,
                    count = report.posts.size,
                    report.posts.size,
                ),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
