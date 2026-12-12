package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminReportsTest {
    @Test
    fun `every call is unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, UnsupportedAdminReports.reports(null, null))
            assertEquals(UNSUPPORTED, UnsupportedAdminReports.report("1"))
            assertEquals(UNSUPPORTED, UnsupportedAdminReports.setState("1", AdminReportState.Closed))
            assertEquals(UNSUPPORTED, UnsupportedAdminReports.assignToSelf("1"))
            assertEquals(UNSUPPORTED, UnsupportedAdminReports.unassign("1"))
            assertEquals(UNSUPPORTED, UnsupportedAdminReports.addNote("1", "looked"))
            assertEquals(UNSUPPORTED, UnsupportedAdminReports.deleteNote("1", "n1"))
        }
}
