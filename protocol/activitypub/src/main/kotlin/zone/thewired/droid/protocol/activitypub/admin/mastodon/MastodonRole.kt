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
    /** The role's name, such as `Moderator`; empty for none. */
    val name: String = "",
)

/** The bit that makes a role an administrator, which may do everything. */
private const val ADMINISTRATOR = 0x1L

/** The bit that lets an account invite others, which every ordinary account has by default. */
private const val INVITE_USERS = 0x10000L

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

/** The role's permission bits; none without a role or when they are unreadable. */
private val MastodonRoleEntity?.bits: Long
    get() = this?.run { permissions.toLongOrNull() } ?: 0L

/** Whether these bits make an administrator. */
internal val MastodonRoleEntity?.isAdministrator: Boolean
    get() = bits and ADMINISTRATOR != 0L

/**
 * Whether this role is a staff role short of administrator: it holds some permission besides inviting,
 * or is named Moderator.
 */
internal val MastodonRoleEntity?.isModeratorRole: Boolean
    get() =
        !isAdministrator &&
            this != null &&
            (bits and INVITE_USERS.inv() != 0L || name.equals("moderator", ignoreCase = true))

/** The staff role these bits describe; unreadable bits count as none. */
internal fun MastodonRoleEntity?.toStaffRole(): StaffRole {
    if (isAdministrator) return StaffRole.ALL
    val granted = bits
    return StaffRole(BITS.filterKeys { granted and it != 0L }.values.toSet())
}
