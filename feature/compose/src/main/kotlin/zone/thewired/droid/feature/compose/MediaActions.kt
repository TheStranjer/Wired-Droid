package zone.thewired.droid.feature.compose

/** What the reader can do with the media of the draft, bundled so the screen takes one parameter for them. */
internal data class MediaActions(
    /** Opens the picker for more files. */
    val onAdd: () -> Unit,
    /** Sets the description of the attachment with the given local id. */
    val onDescriptionChange: (String, String) -> Unit,
    /** Removes the attachment with the given local id. */
    val onRemove: (String) -> Unit,
    /** Uploads the failed attachment with the given local id again. */
    val onRetry: (String) -> Unit,
    /** Flips whether the media is hidden until the reader asks. */
    val onToggleSensitive: () -> Unit,
    /** Hides the note about files of a restored draft that expired. */
    val onDismissExpired: () -> Unit,
)
