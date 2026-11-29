package zone.thewired.droid.core.protocol.signin

/**
 * The first half of a sign-in: where to send the user, and what to keep until they return.
 */
public data class SignInStart(
    /** The address to open in the browser. */
    val authorizeUrl: String,
    /** What to store and hand back to [SignInFlow.finish]. */
    val state: SignInState,
)
