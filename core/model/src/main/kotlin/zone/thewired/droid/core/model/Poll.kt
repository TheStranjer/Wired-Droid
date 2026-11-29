package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * A poll attached to a post.
 */
public data class Poll(
    /** The server's id for the poll. */
    val id: String,
    /** The choices, in the order the author gave them. */
    val options: List<PollOption>,
    /** When voting closes, or null when it never does. */
    val expiresAt: Instant?,
    /** Whether voting has closed. */
    val isExpired: Boolean,
    /** Whether a voter may pick more than one option. */
    val isMultipleChoice: Boolean,
    /** The total number of votes cast. */
    val votesCount: Int,
    /** The number of people who voted, or null when the server does not say. */
    val votersCount: Int?,
    /** The indexes in [options] the signed-in account voted for. */
    val ownVotes: List<Int>,
    /** Whether the signed-in account has voted. */
    val hasVoted: Boolean,
)
