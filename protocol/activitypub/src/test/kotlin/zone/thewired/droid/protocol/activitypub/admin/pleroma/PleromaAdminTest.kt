package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.StaffPermission
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.admin.VERIFY_CREDENTIALS_PATH
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class PleromaAdminTest {
    /** A server whose `verify_credentials` gives [answer]. */
    private fun server(answer: MockAnswer) = MockApi(mapOf(VERIFY_CREDENTIALS_PATH to answer))

    /** The role read from the fixture [name]. */
    private suspend fun roleOf(name: String): Outcome<StaffRole> =
        roleOn(server(MockAnswer(Fixtures.read("api/admin/$name.json"))))

    /** The role read from the server [mock]. */
    private suspend fun roleOn(mock: MockApi): Outcome<StaffRole> =
        PleromaAdmin(api = mock.client, localHost = "example.social").role()

    @Test
    fun `an admin may do everything`() =
        runTest {
            val mock = server(MockAnswer(Fixtures.read("api/admin/own-pleroma-admin.json")))

            assertEquals(Outcome.Success(StaffRole.ALL), roleOn(mock))
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals("/api/v1/accounts/verify_credentials", mock.path())
        }

    @Test
    fun `a moderator without privileges gets the moderation areas`() =
        runTest {
            val expected =
                StaffRole(
                    setOf(
                        StaffPermission.ManageReports,
                        StaffPermission.ManageUsers,
                        StaffPermission.ManagePosts,
                        StaffPermission.ViewModerationLog,
                    ),
                )
            assertEquals(Outcome.Success(expected), roleOf("own-pleroma-moderator"))
        }

    @Test
    fun `privileges decide what a moderator may do`() =
        runTest {
            val expected =
                StaffRole(
                    setOf(StaffPermission.ManageReports, StaffPermission.ManageUsers, StaffPermission.ViewStats),
                )
            assertEquals(Outcome.Success(expected), roleOf("own-pleroma-privileges"))
        }

    @Test
    fun `an ordinary account is not staff`() =
        runTest {
            assertEquals(Outcome.Success(StaffRole.NONE), roleOf("own-pleroma-user"))
        }

    @Test
    fun `an account without a pleroma block is not staff`() =
        runTest {
            val mock = server(MockAnswer("""{"id":"3","username":"ann","acct":"ann"}"""))

            assertEquals(Outcome.Success(StaffRole.NONE), roleOn(mock))
        }

    @Test
    fun `a refused call fails`() =
        runTest {
            val mock = server(MockAnswer(body = "", status = HttpStatusCode.Forbidden))

            assertEquals(Outcome.Failure(SessionError.Forbidden), roleOn(mock))
        }
}
