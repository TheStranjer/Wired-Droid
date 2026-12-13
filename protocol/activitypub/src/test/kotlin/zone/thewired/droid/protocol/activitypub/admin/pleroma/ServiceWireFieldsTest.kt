package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.MailerConfigField
import zone.thewired.droid.core.protocol.admin.MonitoringConfigField
import zone.thewired.droid.core.protocol.admin.OtherConfigField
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

/** Tests where the dialect keeps the settings of the mailer, monitoring and other tabs. */
class ServiceWireFieldsTest {
    @Test
    fun `every mailer monitoring and other field reads from the dialect`() =
        runTest {
            val snapshot = configOf(answering()).config().snapshot()
            val expected: List<ConfigField> =
                MailerConfigField.entries + MonitoringConfigField.entries + OtherConfigField.entries

            assertTrue(snapshot.settings.keys.containsAll(expected))
            assertEquals(ConfigValue.Empty, snapshot.setting(MailerConfigField.ApiKey).value)
        }

    @Test
    fun `the mailer service and its sign-in read as option names`() =
        runTest {
            val snapshot = configOf(answering()).config().snapshot()
            val adapter = snapshot.setting(MailerConfigField.Adapter)

            assertEquals(ConfigValue.Text("smtp"), adapter.value)
            assertTrue(adapter.isStored)
            assertEquals(ConfigValue.Text("always"), snapshot.setting(MailerConfigField.Auth).value)
            assertEquals(ConfigValue.Text("text"), snapshot.setting(MonitoringConfigField.MetricsFormat).value)
            assertEquals(
                texts("users_read", "users_delete", "statistics_read"),
                snapshot.setting(OtherConfigField.AdminPrivileges).value,
            )
        }

    @Test
    fun `a new mailer relay is written under the mailer key`() =
        runTest {
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":"Pleroma.Emails.Mailer",""" +
                        """"value":[{"tuple":[":relay","mail.example"]}]}]}""",
                ),
                posted(mapOf(MailerConfigField.Relay to ConfigValue.Text("mail.example"))),
            )
        }

    @Test
    fun `metrics settings live in their own group`() =
        runTest {
            assertEquals(
                json(
                    """{"configs":[{"group":":prometheus","key":"Pleroma.Web.Endpoint.MetricsExporter",""" +
                        """"value":[{"tuple":[":enabled",true]}]}]}""",
                ),
                posted(mapOf(MonitoringConfigField.Metrics to ConfigValue.Flag(true))),
            )
        }

    /** The body posted when [values] are saved. */
    private suspend fun posted(values: Map<ConfigField, ConfigValue>): JsonElement {
        val mock = answering()
        val saved = configOf(mock).save(values).snapshot()
        assertFalse(saved.isRebootNeeded)
        return json(assertIs<TextContent>(mock.requests.first().body).text)
    }

    /** A server answering with the settings of the three tabs. */
    private fun answering(): MockApi =
        MockApi(mapOf(CONFIG to MockAnswer(Fixtures.read("api/admin/config-pleroma-services.json"))))

    /** The config API over [mock] as the dialect builds it, showing the subkeys the answer leaves out. */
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

    /** A list of the texts [values]. */
    private fun texts(vararg values: String): ConfigValue = ConfigValue.Items(values.map { ConfigValue.Text(it) })

    /** [text] parsed. */
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)
}
