package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The metadata block of a media attachment; only the original size is read. */
@Serializable
internal data class MediaMetaEntity(
    /** The size of the original file. */
    val original: MediaSizeEntity? = null,
)
