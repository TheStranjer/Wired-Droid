package zone.thewired.droid.protocol.activitypub.oauth

import io.ktor.http.Url

/**
 * The authorization code in [callbackUri], or null when the callback cannot be trusted or holds no code.
 *
 * The callback must return to [redirectUri], carry the [expectedState] this sign-in began with, and not
 * report an error (the user denying access arrives as one).
 */
internal fun authorizationCode(
    callbackUri: String,
    redirectUri: String,
    expectedState: String?,
): String? {
    if (!callbackUri.startsWith(redirectUri)) return null
    val parameters = Url(callbackUri).parameters
    if (expectedState == null || parameters["state"] != expectedState) return null
    if ("error" in parameters) return null
    return parameters["code"]?.takeIf { it.isNotBlank() }
}
