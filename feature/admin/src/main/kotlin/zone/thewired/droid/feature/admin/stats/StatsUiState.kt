package zone.thewired.droid.feature.admin.stats

import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.session.SessionError

/** What the stats screen shows. */
public data class StatsUiState(
    /** The numbers, in the server's order. */
    val stats: List<AdminStat> = emptyList(),
    /** Whether they are being loaded. */
    val isLoading: Boolean = true,
    /** What went wrong last. */
    val error: SessionError? = null,
)
