package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An announcement as the admin API answers it. */
@Serializable
internal data class AnnouncementEntity(
    /** Its id. */
    val id: String,
    /** Its HTML. */
    val content: String = "",
    /** When it starts. */
    @SerialName("starts_at") val startsAt: String? = null,
    /** When it ends. */
    @SerialName("ends_at") val endsAt: String? = null,
    /** Whether only dates count. */
    @SerialName("all_day") val isAllDay: Boolean = false,
    /** When it was posted. */
    @SerialName("published_at") val publishedAt: String? = null,
    /** The Pleroma extras. */
    val pleroma: AnnouncementExtrasEntity = AnnouncementExtrasEntity(),
)
