package zone.thewired.droid.core.datastore

import zone.thewired.droid.core.model.AccountKey

/**
 * Keeps the access token of each signed-in account.
 *
 * Tokens never leave this store unencrypted, except as the return value of
 * [load]: they are not logged, not put in a URL and not written anywhere in
 * plain text.
 */
public interface TokenStore {
    /** Stores [token] for [account], replacing any token already stored for it. */
    public suspend fun save(
        account: AccountKey,
        token: String,
    )

    /** The token stored for [account], or null when there is none or it cannot be decrypted. */
    public suspend fun load(account: AccountKey): String?

    /** Removes the token stored for [account], if any. */
    public suspend fun delete(account: AccountKey)
}
