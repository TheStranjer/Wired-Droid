package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.Serializable

/** The relay list as the admin API answers it. */
@Serializable
internal data class RelaysEntity(
    /** The relays. */
    val relays: List<RelayEntity> = emptyList(),
)
