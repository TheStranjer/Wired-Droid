package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API whose account is an administrator. */
    private class RecordingAdmin : FamilyAdmin {
        override val reports: AdminReportsApi = UnsupportedAdminReports

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    @Test
    fun `the role goes to the family's admin api`() =
        runTest {
            val admin =
                ActivityPubAdmin(
                    AdminFamilies(
                        lookup = { Outcome.Success(BackendFamily.Mastodon) },
                        build = { RecordingAdmin() },
                        log = diagnostics.log,
                    ),
                )

            assertEquals(Outcome.Success(StaffRole.ALL), admin.role())
        }
}
