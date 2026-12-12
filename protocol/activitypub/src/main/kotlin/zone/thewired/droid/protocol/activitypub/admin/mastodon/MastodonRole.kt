package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlinx.serialization.Serializable
import zone.thewired.droid.core.protocol.admin.StaffPermission
import zone.thewired.droid.core.protocol.admin.StaffRole

/** The own account as far as its staff role goes, in Mastodon's shape. */
@Serializable
internal data class MastodonOwnAccountEntity(
    /** The account's role, or null when the server sends none. */
    val role: MastodonRoleEntity? = null,
)

/** A Mastodon role. */
@Serializable
internal data class MastodonRoleEntity(
    /** The role's permission bits, as a decimal string. */
    val permissions: String = "0",
)

/** The bit that makes a role an administrator, which may do everything. */
private const val ADMINISTRATOR = 0x1L

/** The permission each of Mastodon's role bits grants. */
private val BITS: Map<Long, StaffPermission> =
    mapOf(
        0x4L to StaffPermission.ViewModerationLog,
        0x8L to StaffPermission.ViewStats,
        0x10L to StaffPermission.ManageReports,
        0x20L to StaffPermission.ManageRelays,
        0x40L to StaffPermission.ManageConfig,
        0x400L to StaffPermission.ManageUsers,
        0x2000L to StaffPermission.ManageAnnouncements,
        0x4000L to StaffPermission.ManageEmoji,
    )

/** The staff role these bits describe; unreadable bits count as none. */
internal fun MastodonRoleEntity?.toStaffRole(): StaffRole {
    val bits = this?.run { permissions.toLongOrNull() } ?: 0L
    if (bits and ADMINISTRATOR != 0L) return StaffRole.ALL
    return StaffRole(BITS.filterKeys { bits and it != 0L }.values.toSet())
}
