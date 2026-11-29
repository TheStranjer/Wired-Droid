package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The answer to registering this app with a server: the credentials it signs in with. */
@Serializable
internal data class AppRegistrationEntity(
    /** The identifier the server gave this app. */
    @SerialName("client_id") val clientId: String,
    /** The secret the server gave this app; never logged or shown. */
    @SerialName("client_secret") val clientSecret: String,
)
