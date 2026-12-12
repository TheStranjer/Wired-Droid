package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeAdminUsersApiTest {
    private val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
    private val session = FakeAccountSession(SampleData.accountKey())

    @Test
    fun `admin user calls are unsupported and recorded by default`() =
        runTest {
            val users = session.admin.users
            val user = SampleData.adminUser()

            assertEquals(unsupported, users.users(AdminUserQuery(text = "ann"), null))
            assertEquals(unsupported, users.user("2"))
            assertEquals(unsupported, users.perform(user, AdminUserAction.Delete))
            assertEquals(unsupported, users.setPolicy(user, AdminPolicy.Sandbox, true))

            assertEquals(
                listOf(
                    "users ann|Any|Any|Any null",
                    "user 2",
                    "perform 2 Delete",
                    "setPolicy 2 Sandbox true",
                ),
                users.calls,
            )
        }

    @Test
    fun `a test can answer the calls`() =
        runTest {
            val users = session.admin.users
            val detail = SampleData.adminUserDetail()
            val page = Page(listOf(detail.user), null, null)
            users.users = { _, _ -> Outcome.Success(page) }
            users.user = { Outcome.Success(detail) }
            users.perform = { _, _ -> Outcome.Success(null) }
            users.setPolicy = { _, _, _ -> Outcome.Success(detail) }

            assertEquals(Outcome.Success(page), users.users(AdminUserQuery(), null))
            assertEquals(Outcome.Success(detail), users.user("2"))
            assertEquals(Outcome.Success(null), users.perform(detail.user, AdminUserAction.Delete))
            assertEquals(Outcome.Success(detail), users.setPolicy(detail.user, AdminPolicy.Sandbox, true))
            assertEquals(AdminUserAction.Deactivate, detail.actions.first())
        }
}
