package zone.thewired.droid.feature.admin.emoji

import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.session.SessionError

/** What the emoji pack screen shows besides its emoji. */
public data class EmojiPackUiState(
    /** The pack, once loaded. */
    val pack: AdminEmojiPack? = null,
    /** Whether the pack is being loaded. */
    val isLoading: Boolean = true,
    /** Whether a change is on its way; the screen disables its buttons meanwhile. */
    val isBusy: Boolean = false,
    /** The share switch as edited, saved with the rest of the metadata. */
    val isSharedDraft: Boolean = false,
    /** Whether the pack was deleted; the screen then leaves. */
    val isDeleted: Boolean = false,
    /** What the app found wrong, until dismissed. */
    val problem: EmojiPackProblem? = null,
    /** What went wrong on the server last, until dismissed. */
    val error: SessionError? = null,
)
