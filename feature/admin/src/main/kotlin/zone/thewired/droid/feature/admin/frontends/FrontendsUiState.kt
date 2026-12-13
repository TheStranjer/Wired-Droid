package zone.thewired.droid.feature.admin.frontends

import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.protocol.session.SessionError

/** What the frontends screen shows. */
public data class FrontendsUiState(
    /** The frontends the server knows. */
    val frontends: List<AdminFrontend> = emptyList(),
    /** Whether they are being loaded. */
    val isLoading: Boolean = true,
    /** Whether an install or default change is on its way. */
    val isBusy: Boolean = false,
    /** What was last done, until dismissed. */
    val notice: FrontendNotice? = null,
    /** What went wrong last, until dismissed. */
    val error: SessionError? = null,
)
