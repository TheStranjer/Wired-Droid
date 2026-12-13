package zone.thewired.droid.feature.admin.emoji

import zone.thewired.droid.core.protocol.session.SessionError

/** What the emoji packs screen shows besides the list. */
public data class EmojiPacksUiState(
    /** Whether a create or reload is on its way; the screen disables those buttons meanwhile. */
    val isBusy: Boolean = false,
    /** Whether the last reload succeeded, until dismissed. */
    val isReloaded: Boolean = false,
    /** What went wrong last, until dismissed. */
    val error: SessionError? = null,
)
