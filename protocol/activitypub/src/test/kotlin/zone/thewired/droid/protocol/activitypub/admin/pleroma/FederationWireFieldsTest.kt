package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.FederationConfigField
import zone.thewired.droid.core.protocol.admin.HttpConfigField
import zone.thewired.droid.core.protocol.admin.MrfConfigField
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

/** Tests where the dialect keeps the settings of the federation, MRF and HTTP tabs. */
class FederationWireFieldsTest {
    @Test
    fun `every federation mrf and http field reads from the dialect`() =
        runTest {
            val settings = configOf(answering()).config().snapshot().settings
            val expected: List<ConfigField> =
                FederationConfigField.entries + MrfConfigField.entries + HttpConfigField.entries

            assertTrue(settings.keys.containsAll(expected))
        }

    @Test
    fun `policies and actions read as option names`() =
        runTest {
            val snapshot = configOf(answering()).config().snapshot()

            assertEquals(texts("object_age", "hashtag"), snapshot.setting(MrfConfigField.Policies).value)
            assertEquals(texts("delist", "strip_followers"), snapshot.setting(MrfConfigField.AgeActions).value)
            assertEquals(texts("tlsv1.2", "tlsv1.3"), snapshot.setting(HttpConfigField.TlsVersions).value)
        }

    @Test
    fun `a blocked server is written with its reason as a wrapped pair`() =
        runTest {
            val blocked = ConfigValue.Tuple(listOf(ConfigValue.Text("spam.example"), ConfigValue.Text("spam")))

            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":mrf_simple",""" +
                        """"value":[{"tuple":[":reject",[{"tuple":["spam.example","spam"]}]]}]}]}""",
                ),
                posted(mapOf(MrfConfigField.Reject to ConfigValue.Items(listOf(blocked)))),
            )
        }

    @Test
    fun `web push keys live in their own group`() =
        runTest {
            assertEquals(
                json(
                    """{"configs":[{"group":":web_push_encryption","key":":vapid_details",""" +
                        """"value":[{"tuple":[":subject","mailto:a@b.c"]}]}]}""",
                ),
                posted(mapOf(HttpConfigField.VapidSubject to ConfigValue.Text("mailto:a@b.c"))),
            )
        }

    /** The body posted when [values] are saved. */
    private suspend fun posted(values: Map<ConfigField, ConfigValue>): JsonElement {
        val mock = answering()
        val saved = configOf(mock).save(values).snapshot()
        assertFalse(saved.isRebootNeeded)
        return json(assertIs<TextContent>(mock.requests.first().body).text)
    }

    /** A server answering with every setting of the three tabs. */
    private fun answering(): MockApi =
        MockApi(mapOf(CONFIG to MockAnswer(Fixtures.read("api/admin/config-pleroma-federation.json"))))

    /** The config API over [mock] with the dialect's own fields, reading only the subkeys the answer holds. */
    private fun configOf(mock: MockApi): PleromaAdminConfig =
        PleromaAdminConfig(
            api = mock.client,
            codec = DialectConfigCodec.PLEROMA,
            fields = DIALECT_CONFIG_FIELDS,
            isPathRequired = true,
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
