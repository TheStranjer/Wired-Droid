package zone.thewired.droid.feature.admin.users

import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests that the account screen can name everything a server offers. */
class UserActionLabelsTest {
    @Test
    fun `every action has a label`() {
        assertTrue(AdminUserAction.entries.all { it in ACTION_LABELS })
    }

    @Test
    fun `every policy has a label`() {
        assertTrue(AdminPolicy.entries.all { it in POLICY_LABELS })
    }

    @Test
    fun `labels are distinct`() {
        assertEquals(ACTION_LABELS.size, ACTION_LABELS.values.toSet().size)
        assertEquals(POLICY_LABELS.size, POLICY_LABELS.values.toSet().size)
    }
}
