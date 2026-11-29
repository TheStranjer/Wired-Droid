package zone.thewired.droid.core.data.signin

import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.protocol.session.SessionError

/** How finishing a sign-in ended. */
public sealed interface CompleteResult {
    /** The account signed in and was stored. */
    public data class Done(
        /** The new account. */
        val account: StoredAccount,
    ) : CompleteResult

    /** The sign-in could not be finished. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : CompleteResult

    /** No sign-in was waiting, so the address was ignored. */
    public data object NothingPending : CompleteResult
}
