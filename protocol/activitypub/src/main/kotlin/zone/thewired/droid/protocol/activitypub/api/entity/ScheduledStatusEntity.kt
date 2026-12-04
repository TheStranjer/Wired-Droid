package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A post the server holds back, as `POST /api/v1/statuses` with `scheduled_at` answers it. */
@Serializable
internal data class ScheduledStatusEntity(
    /** The schedule's id. */
    val id: String,
    /** When the post goes out, in ISO 8601. Required: an answer without it is not a schedule. */
    @SerialName("scheduled_at") val scheduledAt: String,
)
