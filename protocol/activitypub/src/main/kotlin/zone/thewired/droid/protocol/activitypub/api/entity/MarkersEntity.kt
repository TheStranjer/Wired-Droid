package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The read markers of an account; a timeline that was never marked is missing. */
@Serializable
internal data class MarkersEntity(
    /** How far the notifications were read, or null when never set. */
    val notifications: MarkerEntity? = null,
    /** How far the home timeline was read, or null when never set. */
    val home: MarkerEntity? = null,
)
