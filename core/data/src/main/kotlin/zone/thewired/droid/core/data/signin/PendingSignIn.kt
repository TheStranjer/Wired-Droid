package zone.thewired.droid.core.data.signin

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.signin.SignInState

/** A sign-in that is waiting for the user to come back from the browser. */
public data class PendingSignIn(
    /** What the protocol needs to finish the sign-in; holds secrets. */
    val state: SignInState,
    /** What the server can do, as detected when the sign-in began. */
    val capabilities: Capabilities,
    /** What the server limits, as detected when the sign-in began. */
    val limits: ServerLimits,
)
