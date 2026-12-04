package zone.thewired.droid.feature.compose

/** One file the reader attached to the draft, as it is shown and sent. */
public data class AttachmentState(
    /** Names the attachment inside the draft, whatever the server calls it. */
    val localId: String,
    /** Where the file is on the device, to show a preview from. */
    val uri: String,
    /** The file's MIME type; empty until the file has been read. */
    val mimeType: String,
    /**
     * The text for people who cannot see the file; it travels with the upload, and a later change is sent
     * before the post.
     */
    val description: String,
    /** How far the upload got. */
    val status: AttachmentStatus,
    /** The description the server has for the file: the one sent with the upload or by a later change. */
    val sentDescription: String = "",
)
