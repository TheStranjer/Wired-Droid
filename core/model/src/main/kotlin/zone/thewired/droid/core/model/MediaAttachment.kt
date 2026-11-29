package zone.thewired.droid.core.model

/**
 * A file attached to a post.
 */
public data class MediaAttachment(
    /** The server's id for the attachment. */
    val id: String,
    /** The kind of file. */
    val type: MediaType,
    /** The URL of the full file. */
    val url: String,
    /** The URL of a small preview, or null when there is none. */
    val previewUrl: String?,
    /** The author's alt text, or null when there is none. */
    val description: String?,
    /** A compact placeholder for the image while it loads, or null when there is none. */
    val blurhash: String?,
    /** The width in pixels, or null when unknown. */
    val width: Int?,
    /** The height in pixels, or null when unknown. */
    val height: Int?,
)
