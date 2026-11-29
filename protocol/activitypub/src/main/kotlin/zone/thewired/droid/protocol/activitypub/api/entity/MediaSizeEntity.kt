package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The pixel dimensions of an image or video. */
@Serializable
internal data class MediaSizeEntity(
    /** The width in pixels. */
    val width: Int? = null,
    /** The height in pixels. */
    val height: Int? = null,
)
