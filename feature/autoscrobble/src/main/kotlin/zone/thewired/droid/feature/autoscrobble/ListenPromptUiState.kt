package zone.thewired.droid.feature.autoscrobble

/** The listen waiting to be checked, as the pop-up shows and edits it. */
public data class ListenPromptUiState(
    /** The listen's id in the queue. */
    val id: String,
    /** The title, as edited. */
    val title: String,
    /** The artist, as edited; may be blank. */
    val artist: String,
    /** The album, as edited; may be blank. */
    val album: String,
    /** The handles (`@user@host`) of the accounts it will be posted to. */
    val accounts: List<String>,
)

/** Whether the listen can be posted: it has a title. */
public val ListenPromptUiState.isPostable: Boolean get() = title.isNotBlank()
