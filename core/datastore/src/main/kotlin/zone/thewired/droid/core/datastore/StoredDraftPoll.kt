package zone.thewired.droid.core.datastore

/** The poll of a [StoredDraft]. */
public data class StoredDraftPoll(
    /** The choices, as typed. */
    val options: List<String>,
    /** How long the poll stays open, in seconds. */
    val durationSeconds: Int,
    /** Whether a voter may pick several choices. */
    val isMultipleChoice: Boolean,
)
