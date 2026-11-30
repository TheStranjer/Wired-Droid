package zone.thewired.droid.feature.compose

/** What the reader can do with the poll of the draft, bundled so the screen takes one parameter for them. */
internal data class PollActions(
    /** Starts a poll. */
    val onAdd: () -> Unit,
    /** Drops the poll. */
    val onRemove: () -> Unit,
    /** Sets the text of the option at the given index. */
    val onOptionChange: (Int, String) -> Unit,
    /** Adds an empty option. */
    val onAddOption: () -> Unit,
    /** Removes the option at the given index. */
    val onRemoveOption: (Int) -> Unit,
    /** Sets how long the poll stays open, in seconds. */
    val onDurationChange: (Int) -> Unit,
    /** Flips whether a voter may pick more than one option. */
    val onToggleMultiple: () -> Unit,
)
