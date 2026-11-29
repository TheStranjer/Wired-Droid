package zone.thewired.droid.core.data

import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.model.AccountKey

/** A token store that keeps tokens in memory and records what was saved and deleted. */
internal class RecordingTokenStore : TokenStore {
    val tokens = mutableMapOf<AccountKey, String>()
    val saved = mutableListOf<AccountKey>()
    val deleted = mutableListOf<AccountKey>()

    override suspend fun save(
        account: AccountKey,
        token: String,
    ) {
        saved += account
        tokens[account] = token
    }

    override suspend fun load(account: AccountKey): String? = tokens[account]

    override suspend fun delete(account: AccountKey) {
        deleted += account
        tokens.remove(account)
    }
}
