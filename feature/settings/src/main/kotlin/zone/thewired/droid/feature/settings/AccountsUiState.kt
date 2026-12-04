package zone.thewired.droid.feature.settings

import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.model.AccountKey

/** What the accounts screen shows: every signed-in account, and which one is active. */
public data class AccountsUiState(
    /** The accounts, in the order they were added. */
    val accounts: List<StoredAccount> = emptyList(),
    /** The key of the active account, or null when there is none. */
    val activeKey: AccountKey? = null,
)
