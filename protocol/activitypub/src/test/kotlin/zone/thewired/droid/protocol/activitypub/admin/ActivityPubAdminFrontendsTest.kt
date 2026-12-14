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
import zone.thewired.droid.core.testing.session.FakeAdminFrontendsApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminFrontendsTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A family admin API with the recording [frontends] API. */
    private class FrontendFamily(
        override val frontends: AdminFrontendsApi,
    ) : FamilyAdmin {
        /** Stands in for the areas these tests leave alone. */
        private val others = FakeAdminApi()

        override val reports: AdminReportsApi = others.reports

        override val users: AdminUsersApi = others.users

        override val posts: AdminPostsApi = others.posts

        override val config: AdminConfigApi = others.config

        override val emojiPacks: AdminEmojiPacksApi = others.emojiPacks

        override val announcements: AdminAnnouncementsApi = others.announcements

        override val relays: AdminRelaysApi = others.relays

        override val stats: AdminStatsApi = others.stats

        override val moderationLog: AdminModerationLogApi = others.moderationLog

        override val connected: AdminConnectedApi = others.connected

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    /** The family's frontends. */
    private val family = FakeAdminFrontendsApi()

    /** The session's frontends, on a server of the Pleroma family. */
    private val frontends =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { FrontendFamily(family) },
                log = diagnostics.log,
            ),
        ).frontends

    @Test
    fun `every call goes to the family's frontends with its arguments`() =
        runTest {
            val list = Outcome.Success(listOf(AdminSamples.frontend()))
            val done = Outcome.Success(Unit)
            family.frontends = { list }
            family.install = { _, _ -> list }
            family.makePrimary = { _, _ -> done }

            assertEquals(list, frontends.frontends())
            assertEquals(list, frontends.install("admin-fe", "develop"))
            assertEquals(list, frontends.install("admin-fe", null))
            assertEquals(done, frontends.makePrimary("pleroma-fe", "stable"))
            assertEquals(
                listOf(
                    "frontends",
                    "install admin-fe develop",
                    "install admin-fe default",
                    "makePrimary pleroma-fe stable",
                ),
                family.calls,
            )
        }
}
