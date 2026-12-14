package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.admin.AdminModerationLogApi
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.session.FakeAdminApi
import zone.thewired.droid.core.testing.session.FakeAdminStatsApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ActivityPubAdminStatsTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API with the recording [stats] API. */
    private class StatsFamily(
        override val stats: AdminStatsApi,
    ) : FamilyAdmin {
        /** Stands in for the areas these tests leave alone. */
        private val others = FakeAdminApi()

        override val reports: AdminReportsApi = others.reports

        override val users: AdminUsersApi = others.users

        override val posts: AdminPostsApi = others.posts

        override val config: AdminConfigApi = others.config

        override val emojiPacks: AdminEmojiPacksApi = others.emojiPacks

        override val announcements: AdminAnnouncementsApi = others.announcements

        override val frontends: AdminFrontendsApi = others.frontends

        override val relays: AdminRelaysApi = others.relays

        override val moderationLog: AdminModerationLogApi = others.moderationLog

        override val connected: AdminConnectedApi = others.connected

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    /** The family's stats. */
    private val family = FakeAdminStatsApi()

    /** The session's stats, on a server of the Pleroma family. */
    private val stats =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { StatsFamily(family) },
                log = diagnostics.log,
            ),
        ).stats

    @Test
    fun `the call goes to the family's stats with its period`() =
        runTest {
            val answer = Outcome.Success(AdminSamples.stats())
            family.stats = { _, _ -> answer }
            val since = Instant.parse("2026-11-12T00:00:00Z")
            val until = Instant.parse("2026-12-12T00:00:00Z")

            assertEquals(answer, stats.stats(since, until))
            assertEquals(listOf("stats 2026-11-12T00:00:00Z 2026-12-12T00:00:00Z"), family.calls)
        }
}
