package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The Pleroma-dialect extension block of an account; only the privacy flags are read. */
@Serializable
internal data class PleromaAccountEntity(
    /** Whether the list of followers is hidden. */
    @SerialName("hide_followers") val areFollowersHidden: Boolean = false,
    /** Whether the list of followed accounts is hidden. */
    @SerialName("hide_follows") val areFollowsHidden: Boolean = false,
    /** Whether the follower count is hidden. */
    @SerialName("hide_followers_count") val isFollowersCountHidden: Boolean = false,
    /** Whether the following count is hidden. */
    @SerialName("hide_follows_count") val isFollowingCountHidden: Boolean = false,
)
