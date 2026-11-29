package zone.thewired.droid.core.protocol.session

/**
 * Where and how the server sends push messages for an account.
 */
public data class PushSubscription(
    /** The URL the server posts push messages to. */
    val endpoint: String,
    /** The receiver's public key, Base64url. */
    val publicKey: String,
    /** The shared authentication secret, Base64url. */
    val authSecret: String,
)
