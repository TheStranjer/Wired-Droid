package zone.thewired.droid.protocol.activitypub.admin

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The path of the accounts on the server. */
private const val USERS = "/api/v1/pleroma/admin/users"

class ActivityPubAdminUsersTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A server holding one page of accounts and the account 7, which takes policies. */
    private val mock =
        MockApi(
            mapOf(
                USERS to MockAnswer(Fixtures.read("api/admin/users-pleroma.json")),
                "$USERS/7" to MockAnswer(Fixtures.read("api/admin/user-pleroma.json")),
                "$USERS/tag" to MockAnswer("{}"),
            ),
        )

    /** The session's users, on a server of the Pleroma family. */
    private val users =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { family -> familyAdminFor(family, mock.client, "example.social") },
                log = diagnostics.log,
            ),
        ).users

    /** The method and path of every request so far. */
    private fun requests() = mock.requests.map { it.method to it.url.encodedPath }

    @Test
    fun `listing goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(users.users(AdminUserQuery(), null))
            assertEquals(listOf(HttpMethod.Get to USERS), requests())
        }

    @Test
    fun `opening an account goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(users.user("7"))
            assertEquals(listOf(HttpMethod.Get to "$USERS/7"), requests())
        }

    @Test
    fun `acting on an account goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(users.perform(SampleData.adminUser(), AdminUserAction.Delete))
            assertEquals(listOf(HttpMethod.Delete to USERS), requests())
        }

    @Test
    fun `setting a policy goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(users.setPolicy(SampleData.adminUser("7"), AdminPolicy.Sandbox, true))
            assertEquals(listOf(HttpMethod.Put to "$USERS/tag", HttpMethod.Get to "$USERS/7"), requests())
        }
}
