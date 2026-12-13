package zone.thewired.droid.feature.admin.emoji

import zone.thewired.droid.core.protocol.session.SessionError

/** What the get-packs screen shows besides the remote packs. */
public data class EmojiRemoteUiState(
    /** The server whose packs are listed, or null before the first browse. */
    val server: String? = null,
    /** Whether a download, import or upload is on its way. */
    val isBusy: Boolean = false,
    /** The name of the pack last downloaded or uploaded, until dismissed. */
    val added: String? = null,
    /** The names the last import registered (empty: nothing new), or null when there was none. */
    val imported: List<String>? = null,
    /** What the app found wrong, until dismissed. */
    val problem: EmojiPackProblem? = null,
    /** What went wrong on the server last, until dismissed. */
    val error: SessionError? = null,
)
