package zone.thewired.droid.protocol.activitypub.admin.mastodon

import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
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
import kotlin.test.assertIs
import kotlin.time.Instant

/** The path of the dashboard measures. */
private const val MEASURES = "/api/v1/admin/measures"

/** The body that asks for the measures of the tests' period. */
private const val REQUEST =
    """{"keys":["active_users","new_users","interactions","opened_reports","resolved_reports"],""" +
        """"start_at":"2026-11-12","end_at":"2026-12-12"}"""

class MastodonAdminStatsTest {
    /** The start of the period asked for. */
    private val since = Instant.parse("2026-11-12T08:00:00Z")

    /** The end of the period asked for. */
    private val until = Instant.parse("2026-12-12T23:59:00Z")

    /** A server answering [body] with [status] on the measures path. */
    private fun server(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockApi(mapOf(MEASURES to MockAnswer(body = body, status = status)))

    /** What the stats of the server [mock] answer. */
    private suspend fun statsOf(mock: MockApi) = MastodonAdminStats(api = mock.client).stats(since, until)

    @Test
    fun `asks for the dashboard measures of the period`() =
        runTest {
            val mock = server("[]")

            val stats = statsOf(mock)

            assertEquals(Outcome.Success(emptyList<AdminStat>()), stats)
            assertEquals(HttpMethod.Post, mock.requests.single().method)
            assertEquals(MEASURES, mock.path())
            val body = assertIs<TextContent>(mock.requests.single().body)
            assertEquals(REQUEST, body.text)
            assertEquals(ContentType.Application.Json, body.contentType)
        }

    @Test
    fun `reads the totals of the measures`() =
        runTest {
            val mock = server(Fixtures.read("api/admin/measures-mastodon.json"))

            assertEquals(
                Outcome.Success(
                    listOf(
                        AdminStat(AdminStatKind.ActiveUsers, 23),
                        AdminStat(AdminStatKind.NewUsers, 4),
                        AdminStat(AdminStatKind.Interactions, 310),
                        AdminStat(AdminStatKind.OpenedReports, 2),
                        AdminStat(AdminStatKind.ResolvedReports, 1),
                    ),
                ),
                statsOf(mock),
            )
        }

    @Test
    fun `an unreadable total counts as zero`() =
        runTest {
            val mock = server("""[{"key":"new_users","total":"n/a"}]""")

            assertEquals(Outcome.Success(listOf(AdminStat(AdminStatKind.NewUsers, 0))), statsOf(mock))
        }

    @Test
    fun `a role without the dashboard is refused`() =
        runTest {
            val mock = server("""{"error":"This action is not allowed"}""", HttpStatusCode.Forbidden)

            assertEquals(Outcome.Failure(SessionError.Forbidden), statsOf(mock))
        }
}
