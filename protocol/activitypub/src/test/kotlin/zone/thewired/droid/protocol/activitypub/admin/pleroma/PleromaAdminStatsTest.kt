package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatKind
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The path of the stats. */
private const val STATS = "/api/v1/pleroma/admin/stats"

class PleromaAdminStatsTest {
    /** The start of the period asked for, which the dialect ignores. */
    private val since = Instant.parse("2026-11-12T00:00:00Z")

    /** The end of the period asked for. */
    private val until = Instant.parse("2026-12-12T00:00:00Z")

    /** A server answering [body] with [status] on the stats path. */
    private fun server(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockApi(mapOf(STATS to MockAnswer(body = body, status = status)))

    /** What the stats of the server [mock] answer. */
    private suspend fun statsOf(mock: MockApi) = PleromaAdminStats(api = mock.client).stats(since, until)

    @Test
    fun `counts posts by visibility`() =
        runTest {
            val mock = server(Fixtures.read("api/admin/stats-pleroma.json"))

            val stats = statsOf(mock)

            assertEquals(
                Outcome.Success(
                    listOf(
                        AdminStat(AdminStatKind.PublicPosts, 120),
                        AdminStat(AdminStatKind.UnlistedPosts, 30),
                        AdminStat(AdminStatKind.FollowersOnlyPosts, 12),
                        AdminStat(AdminStatKind.DirectPosts, 4),
                    ),
                ),
                stats,
            )
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(STATS, mock.path())
            assertTrue(mock.parameters().isEmpty())
        }

    @Test
    fun `leaves out visibilities the server does not count`() =
        runTest {
            val mock = server("""{"status_visibility":{"public":1}}""")

            assertEquals(Outcome.Success(listOf(AdminStat(AdminStatKind.PublicPosts, 1))), statsOf(mock))
        }

    @Test
    fun `a refused read fails`() =
        runTest {
            val mock = server("""{"error":"Forbidden"}""", HttpStatusCode.Forbidden)

            assertEquals(Outcome.Failure(SessionError.Forbidden), statsOf(mock))
        }
}
