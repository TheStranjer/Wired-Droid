package zone.thewired.droid.feature.admin.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R
import java.text.NumberFormat

/** The space around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The space beside a group's heading and its rows. */
private val SIDE_PADDING = 16.dp

/** The smallest a row is. */
private val MIN_ROW_HEIGHT = 48.dp

/** The server's numbers in two groups, all-time post counts and the last 30 days, with a refresh button. */
@Composable
public fun StatsScreen(
    account: String?,
    state: StatsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = stringResource(R.string.admin_section_stats), onBack = onBack, account = account) {
            BracketButton(
                label = stringResource(R.string.admin_stats_refresh),
                onClick = onRefresh,
                enabled = !state.isLoading,
            )
        }
        state.error?.let { error ->
            ErrorBanner(
                message = error.label(),
                onRetry = onRefresh,
                retryLabel = stringResource(R.string.admin_report_retry),
            )
        }
        val (allTime, period) = state.stats.partition { it.kind in ALL_TIME_KINDS }
        StatGroup(title = R.string.admin_stats_posts, stats = GroupStats(items = allTime))
        StatGroup(title = R.string.admin_stats_period, stats = GroupStats(items = period))
        if (state.stats.isEmpty() && !state.isLoading && state.error == null) {
            Text(
                text = stringResource(R.string.admin_stats_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The numbers of one group, as one stable value: Compose cannot tell that a plain [List] never changes. */
@Immutable
private data class GroupStats(
    /** The numbers, in the server's order; the list is never changed after it is wrapped. */
    val items: List<AdminStat>,
)

/** The numbers [stats] under the heading [title]; nothing at all when the server sent none of them. */
@Composable
private fun StatGroup(
    @StringRes title: Int,
    stats: GroupStats,
    modifier: Modifier = Modifier,
) {
    if (stats.items.isEmpty()) return
    Column(modifier = modifier) {
        PromptHeader(title = stringResource(title), modifier = Modifier.padding(horizontal = SIDE_PADDING))
        stats.items.forEach { StatRow(stat = it) }
    }
}

/** One number: what it counts, then the count, heard as one. */
@Composable
private fun StatRow(
    stat: AdminStat,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_ROW_HEIGHT)
                .padding(horizontal = SIDE_PADDING)
                .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(stat.kind.labelRes()),
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = NumberFormat.getIntegerInstance().format(stat.value),
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}
