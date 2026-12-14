package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The answer to trading an authorization code for an access token. */
@Serializable
internal data class TokenEntity(
    /** The access token; a secret, never logged or shown. */
    @SerialName("access_token") val accessToken: String,
    /** The scopes the server granted, separated by spaces, or null when it did not say. */
    @SerialName("scope") val scope: String? = null,
)
