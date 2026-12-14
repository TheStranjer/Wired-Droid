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
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.session.FakeAdminApi
import zone.thewired.droid.core.testing.session.FakeAdminConfigApi
import zone.thewired.droid.protocol.activitypub.BackendFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubAdminConfigTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A field for the calls under test. */
    private enum class SampleField(
        override val kind: ConfigKind,
    ) : ConfigField {
        /** A text field. */
        Name(ConfigKind.Text),
    }

    /** A family admin API with the recording [config] API. */
    private class ConfigFamily(
        override val config: AdminConfigApi,
    ) : FamilyAdmin {
        /** Stands in for the areas these tests leave alone. */
        private val others = FakeAdminApi()

        override val reports: AdminReportsApi = others.reports

        override val users: AdminUsersApi = others.users

        override val posts: AdminPostsApi = others.posts

        override val emojiPacks: AdminEmojiPacksApi = others.emojiPacks

        override val announcements: AdminAnnouncementsApi = others.announcements

        override val frontends: AdminFrontendsApi = others.frontends

        override val relays: AdminRelaysApi = others.relays

        override val stats: AdminStatsApi = others.stats

        override val moderationLog: AdminModerationLogApi = others.moderationLog

        override val connected: AdminConnectedApi = others.connected

        override suspend fun role() = Outcome.Success(StaffRole.ALL)
    }

    /** The family's config API. */
    private val family = FakeAdminConfigApi()

    /** The session's config API over a family lookup answering [found]. */
    private fun sessionConfig(found: Outcome<BackendFamily>): AdminConfigApi =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { found },
                build = { ConfigFamily(family) },
                log = diagnostics.log,
            ),
        ).config

    @Test
    fun `every call goes to the family's config`() =
        runTest {
            val config = sessionConfig(Outcome.Success(BackendFamily.Pleroma))
            val snapshot = Outcome.Success(ConfigSamples.snapshot(listOf(SampleField.Name)))
            val values = mapOf<ConfigField, ConfigValue>(SampleField.Name to ConfigValue.Text("x"))
            val dropped = setOf<ConfigField>(SampleField.Name)
            val helps = Outcome.Success(mapOf<ConfigField, String>(SampleField.Name to "The name."))
            var saved: Map<ConfigField, ConfigValue>? = null
            var reset: Set<ConfigField>? = null
            family.config = { snapshot }
            family.descriptions = { helps }
            family.save = { values ->
                saved = values
                snapshot
            }
            family.reset = { fields ->
                reset = fields
                snapshot
            }
            family.needsReboot = { Outcome.Success(true) }
            family.restart = { Outcome.Success(Unit) }

            assertEquals(snapshot, config.config())
            assertEquals(helps, config.descriptions())
            assertEquals(snapshot, config.save(values))
            assertEquals(snapshot, config.reset(dropped))
            assertEquals(Outcome.Success(true), config.needsReboot())
            assertEquals(Outcome.Success(Unit), config.restart())
            assertEquals(values, saved)
            assertEquals(dropped, reset)
            assertEquals(
                listOf("config", "descriptions", "save Name", "reset Name", "needsReboot", "restart"),
                family.calls,
            )
        }

    @Test
    fun `a failed family lookup fails every call`() =
        runTest {
            val failure = Outcome.Failure(SessionError.Network("down"))
            val config = sessionConfig(failure)

            assertEquals(failure, config.config())
            assertEquals(failure, config.descriptions())
            assertEquals(failure, config.save(emptyMap()))
            assertEquals(failure, config.reset(emptySet()))
            assertEquals(failure, config.needsReboot())
            assertEquals(failure, config.restart())
            assertEquals(emptyList(), family.calls)
        }
}
