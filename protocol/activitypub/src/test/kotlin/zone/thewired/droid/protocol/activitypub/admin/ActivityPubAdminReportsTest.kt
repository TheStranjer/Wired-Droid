package zone.thewired.droid.protocol.activitypub.admin

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The path of the reports on the server. */
private const val REPORTS = "/api/v1/pleroma/admin/reports"

class ActivityPubAdminReportsTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A server holding one report. */
    private val mock =
        MockApi(
            mapOf(
                REPORTS to MockAnswer(Fixtures.read("api/admin/reports-pleroma.json")),
                "$REPORTS/1" to MockAnswer(Fixtures.read("api/admin/report-pleroma.json")),
                "$REPORTS/1/notes" to MockAnswer("{}"),
                "$REPORTS/1/notes/n1" to MockAnswer("{}"),
            ),
        )

    /** The session's reports, on a server of the Pleroma family. */
    private val reports =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { family -> familyAdminFor(family, mock.client, "example.social") },
                log = diagnostics.log,
            ),
        ).reports

    /** The method and path of every request so far. */
    private fun requests() = mock.requests.map { it.method to it.url.encodedPath }

    @Test
    fun `listing goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(reports.reports(null, null))
            assertEquals(listOf(HttpMethod.Get to REPORTS), requests())
        }

    @Test
    fun `opening a report goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(reports.report("1"))
            assertEquals(listOf(HttpMethod.Get to "$REPORTS/1"), requests())
        }

    @Test
    fun `changing the state goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(reports.setState("1", AdminReportState.Resolved))
            assertEquals(listOf(HttpMethod.Patch to REPORTS, HttpMethod.Get to "$REPORTS/1"), requests())
        }

    @Test
    fun `assigning is unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, reports.assignToSelf("1"))
        }

    @Test
    fun `unassigning is unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, reports.unassign("1"))
        }

    @Test
    fun `adding a note goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(reports.addNote("1", "looked"))
            assertEquals(listOf(HttpMethod.Post to "$REPORTS/1/notes", HttpMethod.Get to "$REPORTS/1"), requests())
        }

    @Test
    fun `deleting a note goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(reports.deleteNote("1", "n1"))
            assertEquals(
                listOf(HttpMethod.Delete to "$REPORTS/1/notes/n1", HttpMethod.Get to "$REPORTS/1"),
                requests(),
            )
        }
}
