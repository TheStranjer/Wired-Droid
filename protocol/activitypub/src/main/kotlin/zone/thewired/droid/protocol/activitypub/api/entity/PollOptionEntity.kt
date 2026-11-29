package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One choice of a poll. */
@Serializable
internal data class PollOptionEntity(
    /** The choice's text. */
    val title: String,
    /** The votes it got; null when the server hides the tally. */
    @SerialName("votes_count") val votesCount: Int? = null,
)
