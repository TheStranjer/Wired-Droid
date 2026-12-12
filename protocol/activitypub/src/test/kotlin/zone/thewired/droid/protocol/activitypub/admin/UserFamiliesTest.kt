package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminUsers
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminUsers
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UserFamiliesTest {
    /** A server whose [path] answers with the fixture [name]. */
    private fun server(
        path: String,
        name: String,
    ) = MockApi(mapOf(path to MockAnswer(Fixtures.read("api/admin/$name.json"))))

    /** What both families must agree on about the account `ann` of [users]. */
    private suspend fun shapeOf(users: AdminUsersApi): List<Any?> {
        val result = users.users(AdminUserQuery(), null)
        val page = assertIs<Outcome.Success<Page<AdminUser>>>(result).value
        val ann = page.items.single { it.nickname == "ann" }
        return listOf(ann.author.handle, ann.isLocal, ann.isActive, ann.email)
    }

    @Test
    fun `every server family maps an account to the same shape`() =
        runTest {
            val pleroma = server("$PLEROMA_ADMIN_ROOT/users", "users-pleroma")
            val mastodon = server("/api/v2/admin/accounts", "users-mastodon")

            assertEquals(
                shapeOf(PleromaAdminUsers(pleroma.client, "example.social")),
                shapeOf(MastodonAdminUsers(mastodon.client, "example.social")),
            )
        }
}
