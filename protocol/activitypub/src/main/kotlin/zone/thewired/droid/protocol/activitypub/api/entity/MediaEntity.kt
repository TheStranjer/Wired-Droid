package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A media attachment of a status. */
@Serializable
internal data class MediaEntity(
    /** The server's identifier for the attachment. */
    val id: String,
    /** The kind of media: `image`, `gifv`, `video`, `audio` or `unknown`. */
    val type: String,
    /** The URL of the file; empty when the server leaves it out. */
    val url: String = "",
    /** The URL of the small preview, if any. */
    @SerialName("preview_url") val previewUrl: String? = null,
    /** The URL on the origin server when the file is cached, if any. */
    @SerialName("remote_url") val remoteUrl: String? = null,
    /** The alt text, if any. */
    val description: String? = null,
    /** The Blurhash placeholder, if any. */
    val blurhash: String? = null,
    /** The file's metadata, if any. */
    val meta: MediaMetaEntity? = null,
)
