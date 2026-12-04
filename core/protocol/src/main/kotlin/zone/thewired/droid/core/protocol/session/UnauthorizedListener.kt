package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.AccountKey

/**
 * Hears that a server refused an account's credentials (a [SessionError.Unauthorized] answer), so the app can
 * ask the person to sign in again. A protocol calls it once per refused request, from any thread.
 */
public fun interface UnauthorizedListener {
    /** A request of [account]'s session was refused because its credentials are no longer accepted. */
    public fun onUnauthorized(account: AccountKey)
}
