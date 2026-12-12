package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MastodonRoleTest {
    @Test
    fun `a role named moderator is a moderator`() {
        assertTrue(MastodonRoleEntity(permissions = "0", name = "Moderator").isModeratorRole)
    }

    @Test
    fun `an administrator is not counted as a moderator`() {
        val role = MastodonRoleEntity(permissions = "1")

        assertTrue(role.isAdministrator)
        assertFalse(role.isModeratorRole)
    }

    @Test
    fun `the everyone role that may only invite is not a moderator`() {
        assertFalse(MastodonRoleEntity(permissions = "65536").isModeratorRole)
    }

    @Test
    fun `no role is neither`() {
        val role: MastodonRoleEntity? = null

        assertFalse(role.isAdministrator)
        assertFalse(role.isModeratorRole)
    }
}
