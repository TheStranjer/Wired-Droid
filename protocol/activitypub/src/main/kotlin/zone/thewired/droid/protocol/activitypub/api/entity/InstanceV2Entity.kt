package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The parts of a server's `/api/v2/instance` document that hold its limits. */
@Serializable
internal data class InstanceV2Entity(
    /** The limits the server publishes; null when it publishes none. */
    val configuration: InstanceV2ConfigurationEntity? = null,
)
