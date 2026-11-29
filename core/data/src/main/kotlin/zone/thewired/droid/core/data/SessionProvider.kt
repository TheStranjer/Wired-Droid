package zone.thewired.droid.core.data

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession

/** Hands out the session of a signed-in account, so features never see tokens or adapters. */
public fun interface SessionProvider {
    /** The session of [account], or null when the account, its token or its protocol is missing. */
    public suspend fun session(account: AccountKey): AccountSession?
}
