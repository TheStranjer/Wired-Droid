package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability

/** The permission each staff-only capability needs; capabilities missing here are for everyone. */
private val STAFF_PERMISSIONS: Map<Capability, StaffPermission> =
    mapOf(
        Capability.AdminReports to StaffPermission.ManageReports,
        Capability.AdminUsers to StaffPermission.ManageUsers,
        Capability.AdminPosts to StaffPermission.ManagePosts,
        Capability.AdminConfig to StaffPermission.ManageConfig,
        Capability.AdminEmojiPacks to StaffPermission.ManageEmoji,
        Capability.AdminAnnouncements to StaffPermission.ManageAnnouncements,
        Capability.AdminFrontends to StaffPermission.ManageFrontends,
        Capability.AdminRelays to StaffPermission.ManageRelays,
        Capability.AdminStats to StaffPermission.ViewStats,
        Capability.AdminModerationLog to StaffPermission.ViewModerationLog,
        Capability.AdminPeerCrawl to StaffPermission.ManageConfig,
        Capability.AdminConnected to StaffPermission.ManageConfig,
    )

/** The permission this capability needs, or null when everyone may use it. */
public fun Capability.staffPermission(): StaffPermission? = STAFF_PERMISSIONS[this]

/** Whether only staff may use this capability. */
public val Capability.isStaffOnly: Boolean
    get() = this in STAFF_PERMISSIONS

/**
 * These capabilities as [role] may use them: every staff-only capability whose permission the role lacks is
 * dropped, so an ordinary account keeps none of them.
 */
public fun Capabilities.forStaff(role: StaffRole): Capabilities =
    Capabilities(
        features.filterTo(mutableSetOf()) { capability -> capability.staffPermission()?.let(role::has) != false },
    )
