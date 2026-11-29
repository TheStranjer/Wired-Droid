package zone.thewired.droid.core.model

/**
 * One choice in a poll.
 */
public data class PollOption(
    /** The text of the choice. */
    val title: String,
    /** The number of votes, or null when the server hides counts until the poll ends. */
    val votesCount: Int?,
)
