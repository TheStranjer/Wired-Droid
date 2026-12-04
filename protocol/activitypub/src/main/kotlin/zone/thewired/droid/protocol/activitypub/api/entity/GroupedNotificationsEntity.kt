package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One page of the grouped notification list: the groups, and the accounts and statuses they name by id. */
@Serializable
internal data class GroupedNotificationsEntity(
    /** The accounts the groups name. */
    val accounts: List<AccountEntity> = emptyList(),
    /** The statuses the groups name. */
    val statuses: List<StatusEntity> = emptyList(),
    /** The groups, newest first. */
    @SerialName("notification_groups") val notificationGroups: List<NotificationGroupEntity> = emptyList(),
)
