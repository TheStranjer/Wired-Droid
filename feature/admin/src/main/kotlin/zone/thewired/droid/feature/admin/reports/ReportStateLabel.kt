package zone.thewired.droid.feature.admin.reports

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.feature.admin.R

/** The bracketed tag that names this state, as rows and the detail show it. */
@StringRes
internal fun AdminReportState.labelRes(): Int =
    when (this) {
        AdminReportState.Open -> R.string.admin_report_state_open
        AdminReportState.Resolved -> R.string.admin_report_state_resolved
        AdminReportState.Closed -> R.string.admin_report_state_closed
    }
