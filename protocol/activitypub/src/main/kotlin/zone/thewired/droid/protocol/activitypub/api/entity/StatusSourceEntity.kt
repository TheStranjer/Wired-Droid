package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A post as its author typed it, as `GET /api/v1/statuses/:id/source` answers it. */
@Serializable
internal data class StatusSourceEntity(
    /** The post's id. */
    val id: String,
    /** The text as typed. */
    val text: String = "",
    /** The content warning as typed; empty when there is none. */
    @SerialName("spoiler_text") val spoilerText: String = "",
)
