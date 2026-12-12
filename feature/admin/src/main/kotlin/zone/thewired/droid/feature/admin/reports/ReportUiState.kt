package zone.thewired.droid.feature.admin.reports

import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.session.SessionError

/** What the report screen shows. */
public data class ReportUiState(
    /** The report, once loaded. */
    val report: AdminReport? = null,
    /** Whether the report is being loaded. */
    val isLoading: Boolean = true,
    /** Whether a change to the report is on its way; the screen disables its buttons meanwhile. */
    val isBusy: Boolean = false,
    /** What went wrong last, until dismissed. */
    val error: SessionError? = null,
)
