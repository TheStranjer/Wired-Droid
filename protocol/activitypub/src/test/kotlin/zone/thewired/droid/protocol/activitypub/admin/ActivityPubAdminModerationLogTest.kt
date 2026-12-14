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
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.session.FakeAdminApi
import zone.thewired.droid.core.testing.session.FakeAdminModerationLogApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminModerationLogTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API with the recording [moderationLog] API. */
    private class LogFamily(
        override val moderationLog: AdminModerationLogApi,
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

        override val stats: AdminStatsApi = others.stats

        override val connected: AdminConnectedApi = others.connected

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    /** The family's moderation log. */
    private val family = FakeAdminModerationLogApi()

    /** The session's moderation log, on a server of the Pleroma family. */
    private val log =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { LogFamily(family) },
                log = diagnostics.log,
            ),
        ).moderationLog

    @Test
    fun `the call goes to the family's log with its search and cursor`() =
        runTest {
            val page = Page(items = listOf(AdminSamples.logEntry()), next = Cursor("page=3"), previous = null)
            val answer = Outcome.Success(page)
            family.entries = { _, _ -> answer }

            assertEquals(answer, log.entries("spammer", Cursor("page=2")))
            assertEquals(listOf("entries spammer page=2"), family.calls)
        }
}
