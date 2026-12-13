package zone.thewired.droid.feature.admin.emoji

/** What the emoji packs screen can ask for. */
public data class EmojiPacksActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Opens the pack with this name. */
    val onOpenPack: (String) -> Unit,
    /** Creates the pack named in the dialog. */
    val onCreatePack: () -> Unit,
    /** Asks the server to reload its emoji. */
    val onReload: () -> Unit,
    /** Forgets the reload notice. */
    val onDismissNotice: () -> Unit,
    /** Forgets the error. */
    val onDismissError: () -> Unit,
    /** Opens the screen that gets packs from elsewhere, or null when there is none. */
    val onOpenRemote: (() -> Unit)? = null,
)
