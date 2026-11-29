package zone.thewired.droid.core.data

import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.model.AccountKey

/** Every signed-in account, and which one is active (decision 7). */
public interface AccountRepository {
    /** The signed-in accounts, in the order they were added. */
    public val accounts: Flow<List<StoredAccount>>

    /**
     * The active account: the one whose storage key is the app settings' active account,
     * else the first account, else null.
     */
    public val activeAccount: Flow<StoredAccount?>

    /**
     * Saves [token] for [account], stores the account (replacing one with the same key)
     * and makes it the active account.
     */
    public suspend fun add(
        account: StoredAccount,
        token: String,
    )

    /**
     * Deletes the token and the account [key]. When it was the active account,
     * the first remaining account becomes active, or none when none remain.
     */
    public suspend fun remove(key: AccountKey)

    /** Makes [key] the active account. */
    public suspend fun setActive(key: AccountKey)
}
