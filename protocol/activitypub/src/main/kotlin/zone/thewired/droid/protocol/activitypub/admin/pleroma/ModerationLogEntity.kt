package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.Serializable

/** One page of the moderation log as the admin API answers it. */
@Serializable
internal data class ModerationLogEntity(
    /** The entries of the page. */
    val items: List<ModerationLogItemEntity> = emptyList(),
    /** How many entries match in all. */
    val total: Int = 0,
)
