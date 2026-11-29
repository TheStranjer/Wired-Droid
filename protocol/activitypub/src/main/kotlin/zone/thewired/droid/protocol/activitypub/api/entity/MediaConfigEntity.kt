package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The limits an instance document puts on attachments. */
@Serializable
internal data class MediaConfigEntity(
    /** The most attachments a post may carry. */
    @SerialName("max_media_attachments") val maxMediaAttachments: Int? = null,
)
