package zone.thewired.droid.feature.settings

import zone.thewired.droid.core.model.AccountKey

/** What the accounts screen reports back. */
public data class AccountsActions(
    /** Makes this account the active one. */
    val onSwitch: (AccountKey) -> Unit,
    /** Signs this account out; the screen has already asked. */
    val onSignOut: (AccountKey) -> Unit,
    /** Opens sign-in to add an account. */
    val onAdd: () -> Unit,
)
