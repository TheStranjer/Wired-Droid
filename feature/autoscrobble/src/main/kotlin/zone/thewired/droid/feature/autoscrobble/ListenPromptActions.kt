package zone.thewired.droid.feature.autoscrobble

/** What the listen pop-up reports back: each thing the reader can change or ask for. */
internal data class ListenPromptActions(
    /** The title was changed to this. */
    val onTitleChange: (String) -> Unit,
    /** The artist was changed to this. */
    val onArtistChange: (String) -> Unit,
    /** The album was changed to this. */
    val onAlbumChange: (String) -> Unit,
    /** Posts the listen. */
    val onPost: () -> Unit,
    /** Drops the listen. */
    val onSkip: () -> Unit,
    /** Back or a tap outside: puts the listen off. */
    val onLater: () -> Unit,
)
