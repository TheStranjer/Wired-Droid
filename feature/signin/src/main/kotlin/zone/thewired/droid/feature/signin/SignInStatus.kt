package zone.thewired.droid.feature.signin

import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.SessionError

/** Where the sign-in screen is in checking the address the person typed. */
public sealed interface SignInStatus {
    /** Nothing is happening: the person is typing. */
    public data object Idle : SignInStatus

    /** The server is being checked. */
    public data object Checking : SignInStatus

    /** The browser is open on the server's sign-in page. */
    public data object WaitingForBrowser : SignInStatus

    /** The text is not a server address. */
    public data object InvalidAddress : SignInStatus

    /** No protocol can sign in to the server. */
    public data class Unsupported(
        /** Why each protocol gave up. */
        val reasons: List<UnsupportedReason>,
    ) : SignInStatus

    /** The server was supported but starting the sign-in failed. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : SignInStatus
}
