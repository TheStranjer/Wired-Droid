package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a poll. */
@Serializable
internal data class CachedPoll(
    /** The server's id for the poll. */
    val id: String,
    /** The choices, in order. */
    val options: List<CachedPollOption>,
    /** When voting closes, as ISO 8601 text, or null. */
    val expiresAt: String?,
    /** Whether voting has closed. */
    val isExpired: Boolean,
    /** Whether several options may be picked. */
    val isMultipleChoice: Boolean,
    /** The number of votes cast. */
    val votesCount: Int,
    /** The number of voters, or null. */
    val votersCount: Int?,
    /** The indexes the signed-in account voted for. */
    val ownVotes: List<Int>,
    /** Whether the signed-in account has voted. */
    val hasVoted: Boolean,
)
