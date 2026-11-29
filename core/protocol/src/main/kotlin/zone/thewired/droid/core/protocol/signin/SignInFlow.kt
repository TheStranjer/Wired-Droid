package zone.thewired.droid.core.protocol.signin

import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome

/**
 * Signing in to a server in the browser, in two steps (decision 7).
 *
 * The Android parts (opening the browser, receiving the redirect, storing the
 * state) live outside this interface.
 */
public interface SignInFlow {
    /** Prepares a sign-in on [server] that returns to [redirectUri], and says where to send the user. */
    public suspend fun start(
        server: ServerAddress,
        redirectUri: String,
    ): Outcome<SignInStart>

    /** Completes the sign-in begun as [state] with the address [callbackUri] the browser returned to. */
    public suspend fun finish(
        state: SignInState,
        callbackUri: String,
    ): Outcome<SignedIn>
}
