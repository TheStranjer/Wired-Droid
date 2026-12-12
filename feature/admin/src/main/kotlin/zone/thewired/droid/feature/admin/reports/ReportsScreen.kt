package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.feature.admin.R

/** The space beside the filter buttons and around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The key of the row that says there are no reports. */
private const val EMPTY_KEY = "wired:admin-reports:empty"

/** The filter buttons in order: the state each shows, null for all, and its label. */
private val FILTERS: List<Pair<AdminReportState?, Int>> =
    listOf(
        AdminReportState.Open to R.string.admin_reports_filter_open,
        AdminReportState.Resolved to R.string.admin_reports_filter_resolved,
        AdminReportState.Closed to R.string.admin_reports_filter_closed,
        null to R.string.admin_reports_filter_all,
    )

/**
 * The reports list: a header with a back button and [account], a row of filter buttons with [filter] lit, then
 * [reports] (each row opens its report through the `onOpen` of [actions]), an empty state, or the paging footer.
 */
@Composable
public fun ReportsScreen(
    account: String?,
    filter: AdminReportState?,
    reports: LazyPagingItems<AdminReport>,
    actions: ReportsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_reports),
            onBack = actions.onBack,
            account = account,
        )
        FilterRow(filter = filter, onSelect = actions.onSelectFilter)
        LazyColumn(modifier = Modifier.weight(1f)) {
            reportRows(reports = reports, onOpen = actions.onOpen)
            reportsFooter(reports)
        }
    }
}

/** One button per filter, with the one that is [filter] lit; they wrap when the text is large. */
@Composable
private fun FilterRow(
    filter: AdminReportState?,
    onSelect: (AdminReportState?) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING)) {
        FILTERS.forEach { (state, label) ->
            BracketButton(
                label = stringResource(label),
                onClick = { onSelect(state) },
                isActive = filter == state,
            )
        }
    }
}

/** The reports, each opening through [onOpen]. */
private fun LazyListScope.reportRows(
    reports: LazyPagingItems<AdminReport>,
    onOpen: (String) -> Unit,
) {
    items(count = reports.itemCount, key = reports.itemKey { it.id }) { index ->
        reports[index]?.let { report ->
            ReportRow(report = report, onOpen = { onOpen(report.id) })
        }
    }
}

/** What follows the reports: how their paging is going, or that there are none. */
private fun LazyListScope.reportsFooter(reports: LazyPagingItems<AdminReport>) {
    // The shared footer has an empty message of its own, so an empty list gets only this one.
    if (reports.loadState.refresh is LoadState.NotLoading && reports.itemCount == 0) {
        item(key = EMPTY_KEY) {
            Text(
                text = stringResource(R.string.admin_reports_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        pagedListFooter(reports)
    }
}
