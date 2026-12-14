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
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.session.FakeAdminStatsApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminPosts
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminReports
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminUsers
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API whose account is an administrator. */
    private class RecordingAdmin : FamilyAdmin {
        override val reports: AdminReportsApi =
            MastodonAdminReports(api = MockApi(emptyMap()).client, localHost = "example.social")

        override val users: AdminUsersApi =
            MastodonAdminUsers(api = MockApi(emptyMap()).client, localHost = "example.social")

        override val posts: AdminPostsApi = MastodonAdminPosts

        override val config: AdminConfigApi = UnsupportedAdminConfig

        override val emojiPacks: AdminEmojiPacksApi = UnsupportedAdminEmojiPacks

        override val announcements: AdminAnnouncementsApi = UnsupportedAdminAnnouncements

        override val frontends: AdminFrontendsApi = UnsupportedAdminFrontends

        override val relays: AdminRelaysApi = UnsupportedAdminRelays

        override val stats: AdminStatsApi = FakeAdminStatsApi()

        override val moderationLog: AdminModerationLogApi = UnsupportedAdminModerationLog

        override val connected: AdminConnectedApi = UnsupportedAdminConnected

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
