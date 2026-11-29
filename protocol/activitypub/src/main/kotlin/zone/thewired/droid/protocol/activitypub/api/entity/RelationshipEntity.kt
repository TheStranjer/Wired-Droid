package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How the signed-in account relates to another account. */
@Serializable
internal data class RelationshipEntity(
    /** The identifier of the other account. */
    val id: String,
    /** Whether the signed-in account follows it. */
    @SerialName("following") val isFollowing: Boolean = false,
    /** Whether it follows the signed-in account. */
    @SerialName("followed_by") val isFollowedBy: Boolean = false,
    /** Whether a follow request to it is pending. */
    @SerialName("requested") val isRequested: Boolean = false,
    /** Whether the signed-in account blocks it. */
    @SerialName("blocking") val isBlocking: Boolean = false,
    /** Whether the signed-in account mutes it. */
    @SerialName("muting") val isMuting: Boolean = false,
)
