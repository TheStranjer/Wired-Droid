package zone.thewired.droid.protocol.activitypub.admin.mastodon

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The path of the reports on the server. */
private const val REPORTS = "/api/v1/admin/reports"

class MastodonAdminReportsTest {
    /** The body of the fixture [name]. */
    private fun fixture(name: String): String = Fixtures.read("api/admin/$name.json")

    /** The reports of the server [mock]. */
    private fun reportsOf(mock: MockApi) = MastodonAdminReports(api = mock.client, localHost = "example.social")

    /** A server that answers [path] with the open report. */
    private fun server(path: String) = MockApi(mapOf(path to MockAnswer(fixture("report-mastodon"))))

    /** Report 1 as read from the fixture [name]. */
    private suspend fun read(name: String): AdminReport {
        val mock = MockApi(mapOf("$REPORTS/1" to MockAnswer(fixture(name))))
        return assertIs<Outcome.Success<AdminReport>>(reportsOf(mock).report("1")).value
    }

    /** Checks that [mock] got one POST, to [path]. */
    private fun assertPosted(
        mock: MockApi,
        path: String,
    ) {
        assertEquals(HttpMethod.Post, mock.requests.single().method)
        assertEquals(path, mock.path())
    }

    @Test
    fun `lists unresolved reports with link paging`() =
        runTest {
            val link = """<https://example.social/api/v1/admin/reports?max_id=1>; rel="next""""
            val mock = MockApi(mapOf(REPORTS to MockAnswer(body = fixture("reports-mastodon"), link = link)))

            val result = reportsOf(mock).reports(AdminReportState.Open, null)

            val page = assertIs<Outcome.Success<Page<AdminReport>>>(result).value
            assertEquals("false", mock.parameters()["resolved"])
            assertEquals("20", mock.parameters()["limit"])
            assertEquals(2, page.items.size)
            assertEquals(Cursor("max_id=1"), page.next)
            assertNull(page.previous)
        }

    @Test
    fun `resolved and closed both list resolved reports`() =
        runTest {
            val states = listOf(AdminReportState.Resolved, AdminReportState.Closed, null)
            val asked =
                states.map { state ->
                    val mock = MockApi(mapOf(REPORTS to MockAnswer("[]")))
                    assertIs<Outcome.Success<*>>(reportsOf(mock).reports(state, null))
                    mock.parameters()["resolved"]
                }

            assertEquals(listOf("true", "true", null), asked)
        }

    @Test
    fun `maps a report as staff see it`() =
        runTest {
            val report = read("report-mastodon")

            assertEquals(AdminReportState.Open, report.state)
            assertEquals("spam@bad.example", report.target.nickname)
            assertEquals(false, report.target.isLocal)
            assertTrue(report.target.isSilenced)
            assertEquals(Handle("spam", "bad.example"), report.target.author.handle)
            assertEquals("ann", report.reporter.nickname)
            assertEquals("hi", report.reporter.registrationReason)
            assertEquals(false, report.reporter.isModerator)
            assertEquals(listOf("50"), report.posts.map { it.id })
            assertTrue(report.notes.isEmpty())
            assertNull(report.assignee)
            assertTrue(report.isAssignable)
            assertEquals(false, report.hasNoteSupport)
        }

    @Test
    fun `an acted-on report is resolved and keeps its assignee`() =
        runTest {
            val report = read("report-mastodon-resolved")

            assertEquals(AdminReportState.Resolved, report.state)
            assertEquals(true, report.assignee?.isModerator)
            assertEquals(false, report.assignee?.isAdmin)
        }

    @Test
    fun `resolving and closing both resolve`() =
        runTest {
            for (state in listOf(AdminReportState.Closed, AdminReportState.Resolved)) {
                val mock = server("$REPORTS/1/resolve")

                assertIs<Outcome.Success<*>>(reportsOf(mock).setState("1", state))

                assertPosted(mock, "$REPORTS/1/resolve")
            }
        }

    @Test
    fun `reopening reopens`() =
        runTest {
            val mock = server("$REPORTS/1/reopen")

            assertIs<Outcome.Success<*>>(reportsOf(mock).setState("1", AdminReportState.Open))

            assertPosted(mock, "$REPORTS/1/reopen")
        }

    @Test
    fun `assigns to self and unassigns`() =
        runTest {
            val assigning = server("$REPORTS/1/assign_to_self")
            val unassigning = server("$REPORTS/1/unassign")

            assertIs<Outcome.Success<*>>(reportsOf(assigning).assignToSelf("1"))
            assertIs<Outcome.Success<*>>(reportsOf(unassigning).unassign("1"))

            assertPosted(assigning, "$REPORTS/1/assign_to_self")
            assertPosted(unassigning, "$REPORTS/1/unassign")
        }

    @Test
    fun `notes are unsupported`() =
        runTest {
            val mock = MockApi(emptyMap())
            val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))

            assertEquals(unsupported, reportsOf(mock).addNote("1", "looked"))
            assertEquals(unsupported, reportsOf(mock).deleteNote("1", "n1"))
            assertTrue(mock.requests.isEmpty())
        }
}
