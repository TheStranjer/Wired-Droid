package zone.thewired.droid.feature.admin.reports

import zone.thewired.droid.core.protocol.admin.AdminReportState

/** What the reports list can ask for. */
public data class ReportsActions(
    /** Leaves the list. */
    val onBack: () -> Unit,
    /** Shows reports in this state, or all when null. */
    val onSelectFilter: (AdminReportState?) -> Unit,
    /** Opens the report with this id. */
    val onOpen: (String) -> Unit,
)
