package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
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
import zone.thewired.droid.core.testing.session.FakeAdminAnnouncementsApi
import zone.thewired.droid.core.testing.session.FakeAdminApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminAnnouncementsTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API with the recording [announcements] API. */
    private class AnnouncementFamily(
        override val announcements: AdminAnnouncementsApi,
    ) : FamilyAdmin {
        /** Stands in for the areas these tests leave alone. */
        private val others = FakeAdminApi()

        override val reports: AdminReportsApi = others.reports

        override val users: AdminUsersApi = others.users

        override val posts: AdminPostsApi = others.posts

        override val config: AdminConfigApi = others.config

        override val emojiPacks: AdminEmojiPacksApi = others.emojiPacks

        override val frontends: AdminFrontendsApi = others.frontends

        override val relays: AdminRelaysApi = others.relays

        override val stats: AdminStatsApi = others.stats

        override val moderationLog: AdminModerationLogApi = others.moderationLog

        override val connected: AdminConnectedApi = others.connected

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    /** The family's announcements. */
    private val family = FakeAdminAnnouncementsApi()

    /** The session's announcements, on a server of the Pleroma family. */
    private val announcements =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { AnnouncementFamily(family) },
                log = diagnostics.log,
            ),
        ).announcements

    @Test
    fun `every call goes to the family's announcements with its arguments`() =
        runTest {
            val one = Outcome.Success(AdminSamples.announcement())
            val page = Outcome.Success(Page(listOf(AdminSamples.announcement()), null, null))
            val done = Outcome.Success(Unit)
            val draft = AdminAnnouncementDraft("Maintenance")
            val sent = mutableListOf<AdminAnnouncementDraft>()
            family.announcements = { page }
            family.announcement = { one }
            family.create = { given ->
                sent += given
                one
            }
            family.update = { _, given ->
                sent += given
                one
            }
            family.delete = { done }

            assertEquals(page, announcements.announcements(Cursor("offset=20")))
            assertEquals(one, announcements.announcement("1"))
            assertEquals(one, announcements.create(draft))
            assertEquals(one, announcements.update("2", draft))
            assertEquals(done, announcements.delete("3"))
            assertEquals(listOf(draft, draft), sent)
            assertEquals(
                listOf(
                    "announcements offset=20",
                    "announcement 1",
                    "create Maintenance",
                    "update 2 Maintenance",
                    "delete 3",
                ),
                family.calls,
            )
        }
}
