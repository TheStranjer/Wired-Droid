package zone.thewired.droid.core.data.signin

import zone.thewired.droid.core.model.AccountKey

/** Keeps the client credentials a sign-in returned, so the account's token can be revoked later. */
public fun interface ClientCredentialsSink {
    /** Stores [credentials] for [account]. */
    public suspend fun save(
        account: AccountKey,
        credentials: String,
    )
}
