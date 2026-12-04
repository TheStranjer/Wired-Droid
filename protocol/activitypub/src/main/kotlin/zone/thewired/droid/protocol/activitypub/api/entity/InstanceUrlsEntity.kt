package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The `configuration.urls` object of an instance document. */
@Serializable
internal data class InstanceUrlsEntity(
    /** The origin of the streaming API, such as `wss://streaming.example.social`; null when not named. */
    val streaming: String? = null,
)
