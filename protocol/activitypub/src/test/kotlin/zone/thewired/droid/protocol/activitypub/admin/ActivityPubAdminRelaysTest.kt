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
import zone.thewired.droid.core.testing.session.FakeAdminRelaysApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminRelaysTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API with the recording [relays] API. */
    private class RelayFamily(
        override val relays: AdminRelaysApi,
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

        override val stats: AdminStatsApi = others.stats

        override val moderationLog: AdminModerationLogApi = others.moderationLog

        override val connected: AdminConnectedApi = others.connected

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    /** The family's relays. */
    private val family = FakeAdminRelaysApi()

    /** The session's relays, on a server of the Pleroma family. */
    private val relays =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { RelayFamily(family) },
                log = diagnostics.log,
            ),
        ).relays

    @Test
    fun `every call goes to the family's relays with its arguments`() =
        runTest {
            val list = Outcome.Success(listOf(AdminSamples.relay()))
            val followed = Outcome.Success(AdminSamples.relay(isFollowedBack = false))
            val done = Outcome.Success(Unit)
            family.relays = { list }
            family.follow = { followed }
            family.unfollow = { _, _ -> done }

            assertEquals(list, relays.relays())
            assertEquals(followed, relays.follow("relay.example"))
            assertEquals(done, relays.unfollow("https://relay.example/actor", true))
            assertEquals(
                listOf(
                    "relays",
                    "follow relay.example",
                    "unfollow https://relay.example/actor true",
                ),
                family.calls,
            )
        }
}
