package zone.thewired.droid.core.data.signout

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession

/**
 * Work another module does on the server before an account signs out, while its token still works; for example
 * ending its push subscription. A step should give up on its own failures; [AccountSignOut] limits its time.
 */
public fun interface SignOutStep {
    /** Does this step for [account], through [session], which is null when the account has none. */
    public suspend fun beforeSignOut(
        account: AccountKey,
        session: AccountSession?,
    )
}
