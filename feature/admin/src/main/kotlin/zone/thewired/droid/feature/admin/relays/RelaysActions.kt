package zone.thewired.droid.feature.admin.relays

import zone.thewired.droid.core.protocol.admin.AdminRelay

/** What the relays screen can ask for. */
public data class RelaysActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Loads the relays again. */
    val onRetry: () -> Unit,
    /** Follows the typed relay. */
    val onFollow: () -> Unit,
    /** Unfollows a relay, forced or not. */
    val onUnfollow: (AdminRelay, Boolean) -> Unit,
    /** Forgets the error. */
    val onDismissError: () -> Unit,
)
