package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeAdminReportsApiTest {
    private val session = FakeAccountSession(SampleData.accountKey())

    @Test
    fun `admin report calls are unsupported and recorded by default`() =
        runTest {
            val unsupported = Outcome.Failure(SessionError.Unsupported(capability = null))
            val reports = session.admin.reports

            assertEquals(unsupported, reports.reports(null, null))
            assertEquals(unsupported, reports.reports(AdminReportState.Open, Cursor("page=2")))
            assertEquals(unsupported, reports.report("1"))
            assertEquals(unsupported, reports.setState("1", AdminReportState.Closed))
            assertEquals(unsupported, reports.assignToSelf("1"))
            assertEquals(unsupported, reports.unassign("1"))
            assertEquals(unsupported, reports.addNote("1", "looked"))
            assertEquals(unsupported, reports.deleteNote("1", "n1"))

            assertEquals(
                listOf(
                    "reports all null",
                    "reports Open page=2",
                    "report 1",
                    "setState 1 Closed",
                    "assignToSelf 1",
                    "unassign 1",
                    "addNote 1 looked",
                    "deleteNote 1 n1",
                ),
                reports.calls,
            )
        }

    @Test
    fun `sample admin data is an open report against a remote-looking account`() {
        assertEquals(AdminReportState.Open, SampleData.adminReport().state)
        assertEquals("9", SampleData.adminReport().target.id)
        assertEquals("user2", SampleData.adminUser().nickname)
    }
}
