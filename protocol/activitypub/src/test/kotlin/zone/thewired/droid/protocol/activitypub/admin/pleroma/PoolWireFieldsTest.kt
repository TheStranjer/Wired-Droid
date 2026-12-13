package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.JobQueueConfigField
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.valueOrNull
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Where the config is read and written. */
private const val CONFIG = "/api/v1/pleroma/admin/config"

/** Tests where the dialect keeps the settings of the job queues tab. */
class PoolWireFieldsTest {
    @Test
    fun `every job queue field reads from the dialect`() =
        runTest {
            val snapshot = configOf(answering()).config().snapshot()

            assertTrue(snapshot.settings.keys.containsAll(JobQueueConfigField.entries))
            assertEquals(ConfigValue.Decimal(0.1), snapshot.setting(JobQueueConfigField.ReclaimMultiplier).value)
            assertEquals(ConfigValue.Whole(50), snapshot.setting(JobQueueConfigField.FederationSize).value)
            assertEquals(ConfigValue.Whole(2), snapshot.setting(JobQueueConfigField.DefaultMaxWaiting).value)
            assertEquals(ConfigValue.Whole(300_000), snapshot.setting(JobQueueConfigField.HackneyUploadTimeout).value)
        }

    @Test
    fun `a pool setting is written under its pool`() =
        runTest {
            val mock = answering()
            val saved = configOf(mock).save(mapOf(JobQueueConfigField.MediaSize to ConfigValue.Whole(80))).snapshot()

            assertFalse(saved.isRebootNeeded)
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":pools",""" +
                        """"value":[{"tuple":[":media",[{"tuple":[":size",80]}]]}]}]}""",
                ),
                json(assertIs<TextContent>(mock.requests.first().body).text),
            )
        }

    /** A server answering with the settings of the pools. */
    private fun answering(): MockApi =
        MockApi(mapOf(CONFIG to MockAnswer(Fixtures.read("api/admin/config-pleroma-pools.json"))))

    /** The config API over [mock] as the dialect builds it. */
    private fun configOf(mock: MockApi): PleromaAdminConfig =
        PleromaAdminConfig(
            api = mock.client,
            codec = DialectConfigCodec.PLEROMA,
            fields = DIALECT_CONFIG_FIELDS,
            isPathRequired = false,
        )

    /** The snapshot of a call that worked. */
    private fun Outcome<AdminConfigSnapshot>.snapshot(): AdminConfigSnapshot = valueOrNull() ?: error("failed: $this")

    /** The setting the snapshot holds for [field]. */
    private fun AdminConfigSnapshot.setting(field: ConfigField): ConfigSetting = settings[field] ?: error("no $field")

    /** [text] parsed. */
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)
}
