package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The path of the accounts on the server. */
private const val USERS = "/api/v1/pleroma/admin/users"

class PleromaAdminUsersTest {
    /** A server holding one page of accounts and the account 7. */
    private val mock =
        MockApi(
            mapOf(
                USERS to MockAnswer(Fixtures.read("api/admin/users-pleroma.json")),
                "$USERS/7" to MockAnswer(Fixtures.read("api/admin/user-pleroma.json")),
            ),
        )

    /** The accounts of the server. */
    private val users = PleromaAdminUsers(api = mock.client, localHost = "example.social")

    /** The page [query] lists from [cursor]. */
    private suspend fun list(
        query: AdminUserQuery = AdminUserQuery(),
        cursor: Cursor? = null,
    ): Page<AdminUser> = assertIs<Outcome.Success<Page<AdminUser>>>(users.users(query, cursor)).value

    @Test
    fun `lists accounts a page at a time`() =
        runTest {
            val page = list()

            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(USERS, mock.path())
            assertEquals("1", mock.parameters()["page"])
            assertEquals("20", mock.parameters()["page_size"])
            assertNull(mock.parameters()["query"])
            assertNull(mock.parameters()["filters"])
            assertEquals(listOf("ann", "spam@bad.example", "newbie"), page.items.map { it.nickname })
            assertEquals(Cursor("page=2"), page.next)
            assertNull(page.previous)
        }

    @Test
    fun `the last page has no next cursor`() =
        runTest {
            val page = list(cursor = Cursor("page=3"))

            assertEquals("3", mock.parameters()["page"])
            assertNull(page.next)
        }

    @Test
    fun `searches and filters`() =
        runTest {
            val page =
                list(
                    AdminUserQuery(
                        text = " ann ",
                        origin = AdminUserOrigin.Local,
                        status = AdminUserStatus.Pending,
                        role = AdminUserRole.Moderators,
                    ),
                )

            assertEquals("ann", mock.parameters()["query"])
            assertEquals("local,need_approval,is_moderator", mock.parameters()["filters"])
            assertEquals(3, page.items.size)
        }

    @Test
    fun `a page says how many accounts it holds at most`() =
        runTest {
            val size = mock.client.get<PleromaAdminUserPageEntity>(path = USERS).map { it.body.pageSize }

            assertEquals(Outcome.Success(20L), size)
        }

    @Test
    fun `every filter has its pleroma name`() {
        val remote =
            AdminUserQuery(
                origin = AdminUserOrigin.Remote,
                status = AdminUserStatus.Active,
                role = AdminUserRole.Admins,
            )
        val deactivated = AdminUserQuery(status = AdminUserStatus.Deactivated)

        assertEquals(listOf("external", "active", "is_admin"), remote.pleromaFilters())
        assertEquals(listOf("deactivated"), deactivated.pleromaFilters())
    }

    @Test
    fun `opens an account with its actions`() =
        runTest {
            val detail = assertIs<Outcome.Success<AdminUserDetail>>(users.user("7")).value

            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals("$USERS/7", mock.path())
            assertEquals("newbie", detail.user.nickname)
            assertEquals("i like the wired", detail.user.registrationReason)
            assertEquals(
                listOf(
                    AdminUserAction.Deactivate,
                    AdminUserAction.ConfirmEmail,
                    AdminUserAction.ResendConfirmation,
                    AdminUserAction.Approve,
                    AdminUserAction.Suggest,
                    AdminUserAction.ForcePasswordReset,
                    AdminUserAction.DisableMfa,
                    AdminUserAction.GrantModerator,
                    AdminUserAction.GrantAdmin,
                    AdminUserAction.Delete,
                ),
                detail.actions,
            )
            assertEquals(AdminPolicy.entries, detail.policies)
        }

    @Test
    fun `writes are not built yet`() =
        runTest {
            val user = SampleData.adminUser()

            assertEquals(UNSUPPORTED, users.perform(user, AdminUserAction.Delete))
            assertEquals(UNSUPPORTED, users.setPolicy(user, AdminPolicy.Sandbox, true))
            assertTrue(mock.requests.isEmpty())
        }
}
