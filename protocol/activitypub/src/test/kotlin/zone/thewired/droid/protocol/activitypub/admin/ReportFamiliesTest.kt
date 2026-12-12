package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminReports
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminReports
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ReportFamiliesTest {
    /** A server whose [path] answers with the fixture [name]. */
    private fun server(
        path: String,
        name: String,
    ) = MockApi(mapOf(path to MockAnswer(Fixtures.read("api/admin/$name.json"))))

    /** What both families must agree on about report 1 of [reports]. */
    private suspend fun shapeOf(reports: AdminReportsApi): List<Any> {
        val report = assertIs<Outcome.Success<AdminReport>>(reports.report("1")).value
        return listOf(
            report.target.author.handle,
            report.reporter.author.handle,
            report.comment,
            report.posts.map { it.id },
            report.state,
            report.target.isLocal,
        )
    }

    @Test
    fun `every server family maps a report to the same shape`() =
        runTest {
            val pleroma = server("$PLEROMA_ADMIN_ROOT/reports/1", "report-pleroma")
            val mastodon = server("$MASTODON_ADMIN_ROOT/reports/1", "report-mastodon")

            assertEquals(
                shapeOf(PleromaAdminReports(pleroma.client, "example.social")),
                shapeOf(MastodonAdminReports(mastodon.client, "example.social")),
            )
        }
}
