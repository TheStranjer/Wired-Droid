package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The thread around a status. */
@Serializable
internal data class ContextEntity(
    /** The statuses above it, oldest first. */
    val ancestors: List<StatusEntity> = emptyList(),
    /** The statuses below it, in thread order. */
    val descendants: List<StatusEntity> = emptyList(),
)
