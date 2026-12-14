package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** The server's answer to a report of impressions. */
@Serializable
internal data class ImpressionsAcceptedEntity(
    /** How many of the reported impressions the server kept. */
    val accepted: Int = 0,
)
