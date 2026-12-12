package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import zone.thewired.droid.core.protocol.admin.StaffPermission
import zone.thewired.droid.core.protocol.admin.StaffRole

/** The own account as far as its staff role goes, in the Pleroma dialect. */
@Serializable
internal data class PleromaOwnAccountEntity(
    /** The Pleroma block, or null when the server sends none. */
    val pleroma: PleromaRoleEntity? = null,
)

/** The role fields of the own account's Pleroma block. */
@Serializable
internal data class PleromaRoleEntity(
    /** Whether the account is an administrator. */
    @SerialName("is_admin") val isAdmin: Boolean = false,
    /** Whether the account is a moderator. */
    @SerialName("is_moderator") val isModerator: Boolean = false,
    /** What the account may do as staff, on servers that name it; null when the server does not. */
    val privileges: List<String>? = null,
)

/** What a moderator may do on a server that names no privileges: the moderation areas. */
private val MODERATOR_DEFAULT =
    setOf(
        StaffPermission.ManageReports,
        StaffPermission.ManageUsers,
        StaffPermission.ManagePosts,
        StaffPermission.ViewModerationLog,
    )

/** The permission each Pleroma privilege grants. */
private val PRIVILEGES: Map<String, StaffPermission> =
    mapOf(
        "reports_manage_reports" to StaffPermission.ManageReports,
        "users_read" to StaffPermission.ManageUsers,
        "users_manage_activation_state" to StaffPermission.ManageUsers,
        "users_manage_tags" to StaffPermission.ManageUsers,
        "users_manage_credentials" to StaffPermission.ManageUsers,
        "users_delete" to StaffPermission.ManageUsers,
        "messages_read" to StaffPermission.ManagePosts,
        "messages_delete" to StaffPermission.ManagePosts,
        "moderation_log_read" to StaffPermission.ViewModerationLog,
        "announcements_manage_announcements" to StaffPermission.ManageAnnouncements,
        "emoji_manage_emoji" to StaffPermission.ManageEmoji,
        "statistics_read" to StaffPermission.ViewStats,
    )

/**
 * The staff role this block describes: an administrator may do everything; a server's `privileges` list decides
 * for anyone else; without the list a moderator gets the moderation areas; everyone else gets nothing.
 */
internal fun PleromaRoleEntity?.toStaffRole(): StaffRole =
    when {
        this == null -> StaffRole.NONE
        isAdmin -> StaffRole.ALL
        privileges != null -> StaffRole(privileges.mapNotNullTo(mutableSetOf()) { PRIVILEGES[it] })
        isModerator -> StaffRole(MODERATOR_DEFAULT)
        else -> StaffRole.NONE
    }
