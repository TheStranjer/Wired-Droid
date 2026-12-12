package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One page of accounts: those on it, how many match in all, and the page size. */
@Serializable
internal data class PleromaAdminUserPageEntity(
    /** The accounts on this page. */
    val users: List<PleromaAdminAccountEntity> = emptyList(),
    /** How many accounts match in all. */
    val count: Long = 0,
    /** How many accounts a page holds. */
    @SerialName("page_size") val pageSize: Long = 0,
)
