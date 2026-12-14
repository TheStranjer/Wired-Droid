package zone.thewired.droid.feature.admin.connected

import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.session.SessionError

/** What the Connected status screen shows. */
public data class ConnectedStatusUiState(
    /** The server's report, or null before one arrives. */
    val status: ConnectedStatus? = null,
    /** Whether it is being loaded. */
    val isLoading: Boolean = true,
    /** What went wrong last. */
    val error: SessionError? = null,
)
