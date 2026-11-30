package zone.thewired.droid.feature.compose

/** How long a new poll stays open unless the reader picks otherwise: one day, in seconds. */
internal const val POLL_DEFAULT_DURATION_SECONDS: Int = 86_400

/** The fewest options a poll keeps. */
internal const val POLL_MIN_OPTIONS: Int = 2

/** The poll the reader is writing. */
public data class PollEditorState(
    /** The texts of the options, in order; blank ones are not sendable. */
    val options: List<String> = List(POLL_MIN_OPTIONS) { "" },
    /** How long the poll stays open, in seconds. */
    val durationSeconds: Int = POLL_DEFAULT_DURATION_SECONDS,
    /** Whether a voter may pick more than one option. */
    val isMultipleChoice: Boolean = false,
)
