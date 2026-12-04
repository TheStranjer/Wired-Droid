package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The `configuration` object of an instance document, shared by the v1 and v2 shapes. */
@Serializable
internal data class InstanceV2ConfigurationEntity(
    /** The limits on post text. */
    val statuses: StatusesConfigEntity? = null,
    /** The limits on attachments. */
    @SerialName("media_attachments") val mediaAttachments: MediaConfigEntity? = null,
    /** The limits on polls. */
    val polls: PollsConfigEntity? = null,
    /** The server's own addresses; null when it names none. */
    val urls: InstanceUrlsEntity? = null,
)
