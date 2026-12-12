package zone.thewired.droid.feature.admin.users

import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction

/** What an account's admin page can ask for. */
public data class UserActions(
    /** Leaves the account. */
    val onBack: () -> Unit,
    /** Loads the account again. */
    val onRetry: () -> Unit,
    /** Does this action to the account. */
    val onPerform: (AdminUserAction) -> Unit,
    /** Turns this policy on or off for the account. */
    val onTogglePolicy: (AdminPolicy) -> Unit,
    /** Forgets the last error. */
    val onDismissError: () -> Unit,
    /** Opens the account's public profile, or null when the app has none to open. */
    val onOpenProfile: ((String) -> Unit)? = null,
)
