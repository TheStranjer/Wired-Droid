package zone.thewired.droid.feature.admin.emoji

import zone.thewired.droid.core.protocol.admin.AdminPackEmoji

/** What the emoji pack screen can ask for. */
public data class EmojiPackActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Loads the pack again. */
    val onRetry: () -> Unit,
    /** Sets the share draft. */
    val onSetShared: (Boolean) -> Unit,
    /** Saves the metadata. */
    val onSave: () -> Unit,
    /** Adds the picked image (a URI string) as the typed shortcode. */
    val onAddEmoji: (String) -> Unit,
    /** Renames an emoji to a new shortcode. */
    val onRename: (AdminPackEmoji, String) -> Unit,
    /** Deletes the emoji with this shortcode. */
    val onDeleteEmoji: (String) -> Unit,
    /** Deletes the pack. */
    val onDeletePack: () -> Unit,
    /** Forgets the problem or error. */
    val onDismissError: () -> Unit,
)
