package zone.thewired.droid.core.protocol.signin

import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress

/**
 * What a sign-in needs to remember while the user is in the browser.
 *
 * The app stores it across process death and hands it back to [SignInFlow.finish].
 */
public data class SignInState(
    /** The protocol that started the sign-in. */
    val protocol: ProtocolId,
    /** The server being signed in to. */
    val server: ServerAddress,
    /** The address the browser returns to when the user is done. */
    val redirectUri: String,
    /** Opaque protocol data; only the protocol that made it reads it. */
    val values: Map<String, String>,
)
