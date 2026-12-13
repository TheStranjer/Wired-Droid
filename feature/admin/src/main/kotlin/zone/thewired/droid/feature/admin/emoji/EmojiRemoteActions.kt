package zone.thewired.droid.feature.admin.emoji

import zone.thewired.droid.core.protocol.admin.AdminEmojiPack

/** What the get-packs screen can ask for. */
public data class EmojiRemoteActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Lists the typed server's packs. */
    val onBrowse: () -> Unit,
    /** Downloads a pack under a name. */
    val onDownload: (AdminEmojiPack, String) -> Unit,
    /** Imports the packs on disk. */
    val onImport: () -> Unit,
    /** Uploads the picked zip (a URI string). */
    val onUploadArchive: (String) -> Unit,
    /** Forgets notices and errors. */
    val onDismiss: () -> Unit,
)
