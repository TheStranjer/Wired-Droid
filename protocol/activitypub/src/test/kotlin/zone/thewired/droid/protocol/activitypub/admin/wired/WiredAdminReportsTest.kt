package zone.thewired.droid.protocol.activitypub.admin.wired

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.admin.VERIFY_CREDENTIALS_PATH
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminReports
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The path of the reports on the server. */
private const val REPORTS = "/api/v1/pleroma/admin/reports"

/** The path that assigns reports. */
private const val ASSIGN = "$REPORTS/assign_account"

class WiredAdminReportsTest {
    /** An answer holding the fixture [name]. */
    private fun fixture(name: String) = MockAnswer(Fixtures.read("api/admin/$name.json"))

    /** Wired's reports on the server [mock]. */
    private fun reportsOf(mock: MockApi) =
        WiredAdminReports(
            dialect = PleromaAdminReports(api = mock.client, localHost = "example.social"),
            api = mock.client,
        )

    /** A server that accepts an assignment, then answers report 1 as assigned to `mod`. */
    private fun assigningServer() =
        MockApi(
            mapOf(
                VERIFY_CREDENTIALS_PATH to fixture("own-pleroma-moderator"),
                ASSIGN to MockAnswer(body = "[]"),
                "$REPORTS/1" to fixture("report-wired-assigned"),
            ),
        )

    /** The report this successful outcome holds. */
    private fun Outcome<AdminReport>.report(): AdminReport = assertIs<Outcome.Success<AdminReport>>(this).value

    /** The JSON text this request sent. */
    private fun HttpRequestData.text(): String = assertIs<TextContent>(body).text

    @Test
    fun `wired reports can be assigned`() =
        runTest {
            val mock =
                MockApi(mapOf(REPORTS to fixture("reports-pleroma"), "$REPORTS/1" to fixture("report-pleroma")))

            val report = reportsOf(mock).report("1").report()
            val page = reportsOf(mock).reports(null, null)

            assertTrue(report.isAssignable)
            val items = assertIs<Outcome.Success<Page<AdminReport>>>(page).value.items
            assertEquals(listOf(true, true), items.map { it.isAssignable })
        }

    @Test
    fun `assigning to self names the signed-in moderator`() =
        runTest {
            val mock = assigningServer()

            val report = reportsOf(mock).assignToSelf("1").report()

            assertEquals("mod", report.assignee?.nickname)
            assertTrue(report.isAssignable)
            val (own, assignment, reread) = mock.requests
            assertEquals(VERIFY_CREDENTIALS_PATH, own.url.encodedPath)
            assertEquals(HttpMethod.Post, assignment.method)
            assertEquals(ASSIGN, assignment.url.encodedPath)
            assertEquals("""{"reports":[{"id":"1","assigned_account":"mod"}]}""", assignment.text())
            assertEquals("$REPORTS/1", reread.url.encodedPath)
        }

    @Test
    fun `unassigning sends null`() =
        runTest {
            val mock = assigningServer()

            assertTrue(reportsOf(mock).unassign("1").report().isAssignable)

            val (assignment, reread) = mock.requests
            assertEquals(ASSIGN, assignment.url.encodedPath)
            assertEquals("""{"reports":[{"id":"1","assigned_account":null}]}""", assignment.text())
            assertEquals("$REPORTS/1", reread.url.encodedPath)
        }

    @Test
    fun `a failed own-account read assigns nothing`() =
        runTest {
            val refused = MockAnswer(body = "", status = HttpStatusCode.Unauthorized)
            val mock = MockApi(mapOf(VERIFY_CREDENTIALS_PATH to refused))

            val result = reportsOf(mock).assignToSelf("1")

            assertEquals(Outcome.Failure(SessionError.Unauthorized), result)
            assertEquals(1, mock.requests.size)
        }

    @Test
    fun `state changes and notes keep reports assignable`() =
        runTest {
            val done = MockAnswer(body = "", status = HttpStatusCode.NoContent)
            val mock =
                MockApi(
                    mapOf(
                        REPORTS to done,
                        "$REPORTS/1/notes" to done,
                        "$REPORTS/1/notes/n1" to done,
                        "$REPORTS/1" to fixture("report-pleroma"),
                    ),
                )
            val reports = reportsOf(mock)

            assertTrue(reports.setState("1", AdminReportState.Closed).report().isAssignable)
            assertTrue(reports.addNote("1", "looked").report().isAssignable)
            assertTrue(reports.deleteNote("1", "n1").report().isAssignable)
        }
}
