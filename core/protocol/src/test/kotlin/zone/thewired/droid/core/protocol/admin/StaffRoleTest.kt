package zone.thewired.droid.core.protocol.admin

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests for [StaffRole]. */
class StaffRoleTest {
    @Test
    fun `none holds nothing and is not staff`() {
        assertTrue(StaffRole.NONE.permissions.isEmpty())
        assertFalse(StaffRole.NONE.isStaff)
        assertFalse(StaffRole.NONE.has(StaffPermission.ManageReports))
    }

    @Test
    fun `all holds every permission`() {
        assertTrue(StaffPermission.entries.all { StaffRole.ALL.has(it) })
        assertTrue(StaffRole.ALL.isStaff)
    }

    @Test
    fun `a moderator role holds only its permissions`() {
        val moderator = StaffRole(setOf(StaffPermission.ManageReports))
        assertTrue(moderator.has(StaffPermission.ManageReports))
        assertFalse(moderator.has(StaffPermission.ManageConfig))
        assertTrue(moderator.isStaff)
    }
}
