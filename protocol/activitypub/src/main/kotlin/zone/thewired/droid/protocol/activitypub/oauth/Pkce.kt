package zone.thewired.droid.protocol.activitypub.oauth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** How many random bytes make a PKCE code verifier. */
private const val VERIFIER_BYTES = 32

/** How many random bytes make the state that ties a callback to its sign-in. */
private const val STATE_BYTES = 16

/** Base64url without padding, the encoding PKCE and the state both use. */
private val UNPADDED_URL_ENCODER: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()

/** [size] random bytes from this generator, as unpadded Base64url text. */
private fun SecureRandom.randomText(size: Int): String {
    val bytes = ByteArray(size)
    nextBytes(bytes)
    return UNPADDED_URL_ENCODER.encodeToString(bytes)
}

/** A fresh PKCE code verifier. */
internal fun SecureRandom.newCodeVerifier(): String = randomText(size = VERIFIER_BYTES)

/** A fresh state value. */
internal fun SecureRandom.newState(): String = randomText(size = STATE_BYTES)

/** The PKCE `S256` challenge for [verifier]: the unpadded Base64url SHA-256 of its ASCII bytes. */
internal fun codeChallengeOf(verifier: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
    return UNPADDED_URL_ENCODER.encodeToString(digest)
}
