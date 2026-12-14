package zone.thewired.droid.feature.admin

import zone.thewired.droid.core.protocol.session.SessionError

/** What the admin home knows about the active account's admin access. */
public data class AdminAccessUiState(
    /** Whether the active account's token lacks the admin scopes, so the home offers the admin sign-in. */
    val isGrantNeeded: Boolean = false,
    /** Whether an admin sign-in is being started. */
    val isStarting: Boolean = false,
    /** Why the last start failed, or null. */
    val error: SessionError? = null,
)
