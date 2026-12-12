package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PleromaUserActionsTest {
    /** A confirmed, approved, active local account without a staff role. */
    private val user = SampleData.adminUser()

    @Test
    fun `a deactivated account can be activated and has no roles to change`() {
        val actions = pleromaActions(user.copy(isActive = false))

        assertEquals(AdminUserAction.Activate, actions.first())
        assertContains(actions, AdminUserAction.ForcePasswordReset)
        assertFalse(AdminUserAction.GrantModerator in actions)
    }

    @Test
    fun `a remote account has neither credentials nor roles nor local policies`() {
        val remote = user.copy(isLocal = false)

        assertEquals(
            listOf(AdminUserAction.Deactivate, AdminUserAction.Suggest, AdminUserAction.Delete),
            pleromaActions(remote),
        )
        assertEquals(
            listOf(
                AdminPolicy.ForceSensitiveMedia,
                AdminPolicy.StripMedia,
                AdminPolicy.ForceUnlisted,
                AdminPolicy.Sandbox,
            ),
            pleromaPolicies(remote),
        )
    }

    @Test
    fun `staff can lose their roles`() {
        val actions = pleromaActions(user.copy(isModerator = true, isAdmin = true))

        assertContains(actions, AdminUserAction.RevokeModerator)
        assertContains(actions, AdminUserAction.RevokeAdmin)
    }

    @Test
    fun `a suggested account can be unsuggested`() {
        val actions = pleromaActions(user.copy(isSuggested = true))

        assertContains(actions, AdminUserAction.Unsuggest)
        assertFalse(AdminUserAction.Suggest in actions)
    }

    @Test
    fun `a confirmed approved account offers neither confirmation nor approval`() {
        val actions = pleromaActions(user)

        assertFalse(AdminUserAction.ConfirmEmail in actions)
        assertFalse(AdminUserAction.ResendConfirmation in actions)
        assertFalse(AdminUserAction.Approve in actions)
    }
}
