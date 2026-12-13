package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tests for how a [StaffRole] limits [Capabilities]. */
class StaffAccessTest {
    private val offered =
        Capabilities(setOf(Capability.Polls, Capability.AdminReports, Capability.AdminConfig))

    @Test
    fun `every admin capability needs a permission`() {
        val needed =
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
        needed.forEach { (capability, permission) ->
            assertTrue(capability.isStaffOnly, "$capability is not staff only")
            assertEquals(permission, capability.staffPermission())
        }
    }

    @Test
    fun `ordinary capabilities are for everyone`() {
        assertFalse(Capability.Polls.isStaffOnly)
        assertNull(Capability.Polls.staffPermission())
    }

    @Test
    fun `an ordinary account keeps no admin capability`() {
        assertEquals(Capabilities(setOf(Capability.Polls)), offered.forStaff(StaffRole.NONE))
    }

    @Test
    fun `a moderator keeps only what the role covers`() {
        val moderator = StaffRole(setOf(StaffPermission.ManageReports))
        assertEquals(
            Capabilities(setOf(Capability.Polls, Capability.AdminReports)),
            offered.forStaff(moderator),
        )
    }

    @Test
    fun `an admin keeps everything`() {
        assertEquals(offered, offered.forStaff(StaffRole.ALL))
    }
}
