package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a media attachment. */
@Serializable
internal data class CachedMedia(
    /** The server's id for the attachment. */
    val id: String,
    /** The media type's enum name. */
    val type: String,
    /** The URL of the full file. */
    val url: String,
    /** The URL of the preview, or null. */
    val previewUrl: String?,
    /** The alt text, or null. */
    val description: String?,
    /** The loading placeholder, or null. */
    val blurhash: String?,
    /** The width in pixels, or null. */
    val width: Int?,
    /** The height in pixels, or null. */
    val height: Int?,
)
