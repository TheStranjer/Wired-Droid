package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A poll attached to a status. */
@Serializable
internal data class PollEntity(
    /** The server's identifier for the poll. */
    val id: String,
    /** When voting closes (ISO 8601), or null when it never does. */
    @SerialName("expires_at") val expiresAt: String? = null,
    /** Whether voting has closed. */
    @SerialName("expired") val isExpired: Boolean = false,
    /** Whether a voter may pick several options. */
    @SerialName("multiple") val isMultiple: Boolean = false,
    /** The total number of votes cast. */
    @SerialName("votes_count") val votesCount: Int = 0,
    /** The number of distinct voters; null when the server does not count them. */
    @SerialName("voters_count") val votersCount: Int? = null,
    /** The choices. */
    val options: List<PollOptionEntity> = emptyList(),
    /** Whether the signed-in account has voted. */
    @SerialName("voted") val hasVoted: Boolean = false,
    /** The indexes of the options the signed-in account picked. */
    @SerialName("own_votes") val ownVotes: List<Int> = emptyList(),
    /** The custom emoji used in the options. */
    val emojis: List<EmojiEntity> = emptyList(),
)
