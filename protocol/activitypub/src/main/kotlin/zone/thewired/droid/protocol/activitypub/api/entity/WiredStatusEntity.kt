package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** Wired's extension block on a status. */
@Serializable
internal data class WiredStatusEntity(
    /** What the Connected timeline says about the status; absent elsewhere. */
    val connected: ConnectedEntity? = null,
)
