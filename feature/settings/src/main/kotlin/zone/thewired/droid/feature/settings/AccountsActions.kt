package zone.thewired.droid.feature.settings

import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Visibility

/** What the accounts screen reports back. */
public data class AccountsActions(
    /** Makes this account the active one. */
    val onSwitch: (AccountKey) -> Unit,
    /** Signs this account out; the screen has already asked. */
    val onSignOut: (AccountKey) -> Unit,
    /** Opens sign-in to add an account. */
    val onAdd: () -> Unit,
    /** Saves who the active account's new posts reach. */
    val onSetVisibility: (Visibility) -> Unit,
    /** Saves whether the active account's new posts start with their media marked sensitive. */
    val onSetSensitive: (Boolean) -> Unit,
    /** Saves which timeline the active account opens on. */
    val onSetDefaultTimeline: (DefaultTimeline) -> Unit = {},
)
