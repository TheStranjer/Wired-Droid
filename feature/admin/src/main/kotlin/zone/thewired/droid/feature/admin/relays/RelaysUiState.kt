package zone.thewired.droid.feature.admin.relays

import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.session.SessionError

/** What the relays screen shows. */
public data class RelaysUiState(
    /** The relays the server follows or asked to follow. */
    val relays: List<AdminRelay> = emptyList(),
    /** Whether they are being loaded. */
    val isLoading: Boolean = true,
    /** Whether a follow or unfollow is on its way. */
    val isBusy: Boolean = false,
    /** What went wrong last, until dismissed. */
    val error: SessionError? = null,
)
