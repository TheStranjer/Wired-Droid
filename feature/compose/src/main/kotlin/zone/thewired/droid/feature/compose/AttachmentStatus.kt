package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.protocol.session.SessionError

/** Where an attachment of the draft is on its way to the server. */
public sealed interface AttachmentStatus {
    /** The file is being read or sent. */
    public data object Uploading : AttachmentStatus

    /** The server has the file under the id [mediaId] but is still processing it; a post waits for it. */
    public data class Processing(
        /** The id the server gave the file. */
        val mediaId: String,
    ) : AttachmentStatus

    /** The server has the file under the id [mediaId], and a post can attach it. */
    public data class Uploaded(
        /** The id the server gave the file. */
        val mediaId: String,
    ) : AttachmentStatus

    /** The file could not be read or sent; the reader may retry or remove it. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : AttachmentStatus
}
