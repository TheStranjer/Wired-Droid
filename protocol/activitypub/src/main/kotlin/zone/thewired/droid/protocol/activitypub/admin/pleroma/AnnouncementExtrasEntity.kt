package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What the Pleroma dialect adds to an announcement. */
@Serializable
internal data class AnnouncementExtrasEntity(
    /** The text the admin typed. */
    @SerialName("raw_content") val rawContent: String? = null,
)
