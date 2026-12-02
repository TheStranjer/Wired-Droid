package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The answer of the unread notification count. */
@Serializable
internal data class UnreadCountEntity(
    /** How many notifications are newer than the read marker. */
    val count: Int = 0,
)
