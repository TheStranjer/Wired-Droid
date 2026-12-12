package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.admin.AdminPolicy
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
private const val REPORTS = "/api/v1/pleroma/admin/reports"

class PleromaAdminReportsTest {
    /** An answer holding the fixture [name]. */
    private fun fixture(name: String) = MockAnswer(Fixtures.read("api/admin/$name.json"))

    /** The reports of the server [mock]. */
    private fun reportsOf(mock: MockApi) = PleromaAdminReports(api = mock.client, localHost = "example.social")

    /** A server whose report 1 is the fixture [name]. */
    private fun server(name: String = "report-pleroma") = MockApi(mapOf("$REPORTS/1" to fixture(name)))

    /** Report 1 as read from the fixture [name]. */
    private suspend fun read(name: String): AdminReport =
        assertIs<Outcome.Success<AdminReport>>(reportsOf(server(name)).report("1")).value

    /** The JSON text this request sent. */
    private fun HttpRequestData.text(): String = assertIs<TextContent>(body).text

    @Test
    fun `lists open reports a page at a time`() =
        runTest {
            val mock = MockApi(mapOf(REPORTS to fixture("reports-pleroma")))

            val result = reportsOf(mock).reports(AdminReportState.Open, null)

            val page = assertIs<Outcome.Success<Page<AdminReport>>>(result).value
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(REPORTS, mock.path())
            assertEquals("1", mock.parameters()["page"])
            assertEquals("20", mock.parameters()["page_size"])
            assertEquals("open", mock.parameters()["state"])
            assertEquals(listOf("1", "2"), page.items.map { it.id })
            assertEquals(AdminReportState.Closed, page.items.last().state)
            assertEquals(Cursor("page=2"), page.next)
            assertNull(page.previous)
        }

    @Test
    fun `the last page has no next cursor`() =
        runTest {
            val mock = MockApi(mapOf(REPORTS to fixture("reports-pleroma")))

            val result = reportsOf(mock).reports(null, Cursor("page=2"))

            assertNull(assertIs<Outcome.Success<Page<AdminReport>>>(result).value.next)
            assertEquals("2", mock.parameters()["page"])
            assertNull(mock.parameters()["state"])
        }

    @Test
    fun `maps a report as staff see it`() =
        runTest {
            val report = read("report-pleroma")

            assertEquals(AdminReportState.Open, report.state)
            assertEquals(Handle("spam", "bad.example"), report.target.author.handle)
            assertEquals(false, report.target.isLocal)
            assertEquals(setOf(AdminPolicy.StripMedia), report.target.policies)
            assertTrue(report.target.author.isBot)
            assertEquals(Handle("ann", "example.social"), report.reporter.author.handle)
            assertEquals("ann@example.social", report.reporter.email)
            assertEquals("spam", report.comment)
            assertEquals(listOf("50"), report.posts.map { it.id })
            assertEquals(listOf("checked the thread"), report.notes.map { it.content })
            assertNull(report.notes.single().authorNickname)
            assertNull(report.assignee)
            assertEquals(false, report.isAssignable)
            assertTrue(report.hasNoteSupport)
        }

    @Test
    fun `reads pleroma's merged account shape`() =
        runTest {
            val report = read("report-pleroma-merged")

            assertEquals("spam@bad.example", report.target.nickname)
            assertEquals("ann", report.notes.single().authorNickname)
        }

    @Test
    fun `an unknown state counts as open and an assignee is read`() =
        runTest {
            val account = """{"id":"9","nickname":"spam@bad.example"}"""
            val body =
                """{"id":"1","state":"new","account":$account,"actor":$account,""" +
                    """"assigned_account":{"id":"2","nickname":"ann","roles":{"moderator":true}}}"""
            val mock = MockApi(mapOf("$REPORTS/1" to MockAnswer(body)))

            val result = reportsOf(mock).report("1")

            val report = assertIs<Outcome.Success<AdminReport>>(result).value
            assertEquals(AdminReportState.Open, report.state)
            assertEquals("", report.comment)
            assertEquals("ann", report.assignee?.nickname)
            assertEquals(true, report.assignee?.isModerator)
        }

    @Test
    fun `closing a report sends its new state and reads it again`() =
        runTest {
            val mock =
                MockApi(
                    mapOf(
                        REPORTS to MockAnswer(body = "", status = HttpStatusCode.NoContent),
                        "$REPORTS/1" to fixture("report-pleroma"),
                    ),
                )

            assertIs<Outcome.Success<*>>(reportsOf(mock).setState("1", AdminReportState.Closed))

            val (change, reread) = mock.requests
            assertEquals(HttpMethod.Patch, change.method)
            assertEquals("""{"reports":[{"id":"1","state":"closed"}]}""", change.text())
            assertEquals(HttpMethod.Get, reread.method)
            assertEquals("$REPORTS/1", reread.url.encodedPath)
        }

    @Test
    fun `resolving a report uses pleroma's name for it`() =
        runTest {
            val mock = MockApi(mapOf(REPORTS to MockAnswer("{}"), "$REPORTS/1" to fixture("report-pleroma")))

            assertIs<Outcome.Success<*>>(reportsOf(mock).setState("1", AdminReportState.Resolved))

            assertEquals("""{"reports":[{"id":"1","state":"resolved"}]}""", mock.requests.first().text())
        }

    @Test
    fun `a failed state change is not followed by a read`() =
        runTest {
            val mock = MockApi(mapOf(REPORTS to MockAnswer(body = "", status = HttpStatusCode.Forbidden)))

            val result = reportsOf(mock).setState("1", AdminReportState.Closed)

            assertEquals(Outcome.Failure(SessionError.Forbidden), result)
            assertEquals(1, mock.requests.size)
        }

    @Test
    fun `adds a note and reads the report again`() =
        runTest {
            val mock = MockApi(mapOf("$REPORTS/1/notes" to MockAnswer("{}"), "$REPORTS/1" to fixture("report-pleroma")))

            assertIs<Outcome.Success<*>>(reportsOf(mock).addNote("1", "looked"))

            val (note, reread) = mock.requests
            assertEquals(HttpMethod.Post, note.method)
            assertEquals("$REPORTS/1/notes", note.url.encodedPath)
            assertEquals("""{"content":"looked"}""", note.text())
            assertEquals("$REPORTS/1", reread.url.encodedPath)
        }

    @Test
    fun `deletes a note and reads the report again`() =
        runTest {
            val mock =
                MockApi(
                    mapOf("$REPORTS/1/notes/n1" to MockAnswer("{}"), "$REPORTS/1" to fixture("report-pleroma")),
                )

            assertIs<Outcome.Success<*>>(reportsOf(mock).deleteNote("1", "n1"))

            val (deletion, reread) = mock.requests
            assertEquals(HttpMethod.Delete, deletion.method)
            assertEquals("$REPORTS/1/notes/n1", deletion.url.encodedPath)
            assertEquals("$REPORTS/1", reread.url.encodedPath)
        }

    @Test
    fun `assignment is unsupported`() =
        runTest {
            val mock = server()
            val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))

            assertEquals(unsupported, reportsOf(mock).assignToSelf("1"))
            assertEquals(unsupported, reportsOf(mock).unassign("1"))
            assertTrue(mock.requests.isEmpty())
        }

    @Test
    fun `every policy tag maps back to its policy`() {
        val tags = PLEROMA_POLICY_TAGS.values + "other"

        val user = PleromaAdminAccountEntity(id = "1", nickname = "ann", tags = tags).toAdminUser("example.social")

        assertEquals(AdminPolicy.entries.toSet(), user.policies)
    }
}
