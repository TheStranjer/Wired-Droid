package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** Why the Connected timeline picked a status. */
@Serializable
internal data class ConnectedEntity(
    /** The reasons, strongest first. */
    val reasons: List<ConnectedReasonEntity> = emptyList(),
)
