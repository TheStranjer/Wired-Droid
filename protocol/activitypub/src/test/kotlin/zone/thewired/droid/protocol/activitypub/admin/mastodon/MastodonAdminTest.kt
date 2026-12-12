package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.StaffPermission
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.admin.VERIFY_CREDENTIALS_PATH
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class MastodonAdminTest {
    /** The role read from a `verify_credentials` answer of [body]. */
    private suspend fun roleOf(body: String): Outcome<StaffRole> =
        MockApi(mapOf(VERIFY_CREDENTIALS_PATH to MockAnswer(body)))
            .let { MastodonAdmin(api = it.client, localHost = "example.social") }
            .role()

    /** The body of the fixture [name]. */
    private fun fixture(name: String): String = Fixtures.read("api/admin/$name.json")

    @Test
    fun `an administrator may do everything`() =
        runTest {
            assertEquals(Outcome.Success(StaffRole.ALL), roleOf(fixture("own-mastodon-admin")))
        }

    @Test
    fun `a moderator's bits decide what it may do`() =
        runTest {
            val expected =
                StaffRole(
                    setOf(
                        StaffPermission.ManageUsers,
                        StaffPermission.ManageConfig,
                        StaffPermission.ManageReports,
                        StaffPermission.ViewStats,
                        StaffPermission.ViewModerationLog,
                    ),
                )
            assertEquals(Outcome.Success(expected), roleOf(fixture("own-mastodon-moderator")))
        }

    @Test
    fun `an ordinary account is not staff`() =
        runTest {
            assertEquals(Outcome.Success(StaffRole.NONE), roleOf(fixture("own-mastodon-user")))
        }

    @Test
    fun `unreadable bits count as none`() =
        runTest {
            val body = """{"id":"3","username":"ann","acct":"ann","role":{"permissions":"x"}}"""

            assertEquals(Outcome.Success(StaffRole.NONE), roleOf(body))
        }

    @Test
    fun `an account without a role is not staff`() =
        runTest {
            val body = """{"id":"3","username":"ann","acct":"ann"}"""

            assertEquals(Outcome.Success(StaffRole.NONE), roleOf(body))
        }
}
