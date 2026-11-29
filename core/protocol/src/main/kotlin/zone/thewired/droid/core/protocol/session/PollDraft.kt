package zone.thewired.droid.core.protocol.session

/**
 * A poll the user is attaching to a new post.
 */
public data class PollDraft(
    /** The texts of the options. */
    val options: List<String>,
    /** How long the poll stays open, in seconds. */
    val expiresInSeconds: Int,
    /** Whether a voter may pick more than one option. */
    val isMultipleChoice: Boolean,
)
