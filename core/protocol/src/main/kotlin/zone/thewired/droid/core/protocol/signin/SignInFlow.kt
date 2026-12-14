package zone.thewired.droid.core.protocol.signin

import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/**
 * Signing in to a server in the browser, in two steps (decision 7).
 *
 * The Android parts (opening the browser, receiving the redirect, storing the
 * state) live outside this interface.
 *
 * Only Kotlin implements it, so the default [revoke] gets no `DefaultImpls`
 * bridge: nothing would call one.
 */
@JvmDefaultWithoutCompatibility
public interface SignInFlow {
    /**
     * Prepares a sign-in on [server] that returns to [redirectUri] and asks for [access], and says where to send
     * the user.
     */
    public suspend fun start(
        server: ServerAddress,
        redirectUri: String,
        access: SignInAccess = SignInAccess.Standard,
    ): Outcome<SignInStart>

    /** Completes the sign-in begun as [state] with the address [callbackUri] the browser returned to. */
    public suspend fun finish(
        state: SignInState,
        callbackUri: String,
    ): Outcome<SignedIn>

    /**
     * Asks [server] to invalidate [token], for signing out, with the [clientCredentials] the sign-in returned.
     * A protocol without revocation answers [SessionError.Unsupported].
     */
    public suspend fun revoke(
        server: ServerAddress,
        token: String,
        clientCredentials: String?,
    ): Outcome<Unit> = Outcome.Failure(SessionError.Unsupported(capability = null))
}
