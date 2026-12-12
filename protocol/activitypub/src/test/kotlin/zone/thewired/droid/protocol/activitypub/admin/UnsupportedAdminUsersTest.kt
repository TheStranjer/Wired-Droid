package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminUsersTest {
    @Test
    fun `every call is unsupported`() =
        runTest {
            val user = SampleData.adminUser()

            assertEquals(UNSUPPORTED, UnsupportedAdminUsers.users(AdminUserQuery(), null))
            assertEquals(UNSUPPORTED, UnsupportedAdminUsers.user("1"))
            assertEquals(UNSUPPORTED, UnsupportedAdminUsers.perform(user, AdminUserAction.Delete))
            assertEquals(UNSUPPORTED, UnsupportedAdminUsers.setPolicy(user, AdminPolicy.Sandbox, true))
        }
}
