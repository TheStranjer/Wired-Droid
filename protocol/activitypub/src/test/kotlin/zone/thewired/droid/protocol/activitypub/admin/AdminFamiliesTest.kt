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
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.session.FakeAdminStatsApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminPosts
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminReports
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdminUsers
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class AdminFamiliesTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API that only says nobody is staff. */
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

        override suspend fun role() = Outcome.Success(StaffRole.NONE)
    }

    @Test
    fun `the family is looked up once`() =
        runTest {
            var lookups = 0
            val built = mutableListOf<BackendFamily>()
            val families =
                AdminFamilies(
                    lookup = {
                        lookups++
                        Outcome.Success(BackendFamily.Pleroma)
                    },
                    build = { family ->
                        built += family
                        RecordingAdmin()
                    },
                    log = diagnostics.log,
                )

            assertEquals(Outcome.Success(StaffRole.NONE), families.call { it.role() })
            assertEquals(Outcome.Success(StaffRole.NONE), families.call { it.role() })
            assertEquals(1, lookups)
            assertEquals(listOf(BackendFamily.Pleroma), built)
        }

    @Test
    fun `a failed lookup fails the call and is tried again`() =
        runTest {
            val failure = Outcome.Failure(SessionError.Network("down"))
            val answers = ArrayDeque(listOf(failure, Outcome.Success(BackendFamily.Mastodon)))
            val families =
                AdminFamilies(
                    lookup = { answers.removeFirst() },
                    build = { RecordingAdmin() },
                    log = diagnostics.log,
                )

            assertEquals(failure, families.call { it.role() })
            assertEquals(Outcome.Success(StaffRole.NONE), families.call { it.role() })
            assertEquals(0, answers.size)
        }
}
