package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The quote block of a status, as Mastodon 4.5 and later describe it. */
@Serializable
internal data class QuoteEntity(
    /** The approval state: `accepted`, `pending`, `rejected`, `revoked`, `deleted` or `unauthorized`. */
    val state: String = "",
    /** The quoted status; null unless the quote can be shown. */
    @SerialName("quoted_status") val quotedStatus: StatusEntity? = null,
    /** The quoted status's id, in the shallow form some nested places use instead of the status. */
    @SerialName("quoted_status_id") val quotedStatusId: String? = null,
)
