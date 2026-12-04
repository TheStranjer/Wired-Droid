package zone.thewired.droid.core.datastore

/** One file attached to a [StoredDraft]. */
public data class StoredDraftMedia(
    /** Where the file is on the device. */
    val uri: String,
    /** The file's MIME type, or empty when unknown. */
    val mimeType: String,
    /** The description the reader wrote. */
    val description: String,
    /** The id the server gave the file, or null when it was not uploaded. */
    val mediaId: String?,
    /** The description the server has. */
    val sentDescription: String,
)
