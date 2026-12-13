package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.LinkConfigField
import zone.thewired.droid.core.protocol.admin.MediaProxyConfigField
import zone.thewired.droid.core.protocol.admin.PostConfigField
import zone.thewired.droid.core.protocol.admin.UploadConfigField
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

/** Tests where the dialect keeps the settings of the posts, link previews, uploads and media proxy tabs. */
class MediaWireFieldsTest {
    @Test
    fun `every post link upload and media proxy field reads from the dialect`() =
        runTest {
            val settings = configOf(answering()).config().snapshot().settings
            val expected: List<ConfigField> =
                PostConfigField.entries + LinkConfigField.entries + UploadConfigField.entries +
                    MediaProxyConfigField.entries

            assertTrue(settings.keys.containsAll(expected))
        }

    @Test
    fun `the uploader reads as its option name and is stored`() =
        runTest {
            val snapshot = configOf(answering()).config().snapshot()
            val uploader = snapshot.setting(UploadConfigField.Uploader)

            assertEquals(ConfigValue.Text("s3"), uploader.value)
            assertTrue(uploader.isStored)
            assertEquals(
                ConfigValue.Text("script"),
                snapshot.setting(MediaProxyConfigField.InvalidationProvider).value,
            )
        }

    @Test
    fun `proxy options are written under proxy_opts`() =
        runTest {
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":media_proxy",""" +
                        """"value":[{"tuple":[":proxy_opts",[{"tuple":[":redirect_on_failure",true]},""" +
                        """{"tuple":[":max_body_length",1]}]]}]}]}""",
                ),
                posted(
                    mapOf(
                        MediaProxyConfigField.RedirectOnFailure to ConfigValue.Flag(true),
                        MediaProxyConfigField.MaxBodyLength to ConfigValue.Whole(1),
                    ),
                ),
            )
        }

    @Test
    fun `invalidation headers are written as wrapped pairs`() =
        runTest {
            val header = ConfigValue.Tuple(listOf(ConfigValue.Text("X-Purge"), ConfigValue.Text("1")))

            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":"Pleroma.Web.MediaProxy.Invalidation.Http",""" +
                        """"value":[{"tuple":[":headers",[{"tuple":["X-Purge","1"]}]]}]}]}""",
                ),
                posted(mapOf(MediaProxyConfigField.HttpHeaders to ConfigValue.Items(listOf(header)))),
            )
        }

    /** The body posted when [values] are saved. */
    private suspend fun posted(values: Map<ConfigField, ConfigValue>): JsonElement {
        val mock = answering()
        val saved = configOf(mock).save(values).snapshot()
        assertFalse(saved.isRebootNeeded)
        return json(assertIs<TextContent>(mock.requests.first().body).text)
    }

    /** A server answering with every setting of the four tabs. */
    private fun answering(): MockApi =
        MockApi(mapOf(CONFIG to MockAnswer(Fixtures.read("api/admin/config-pleroma-media.json"))))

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

    /** [text] parsed. */
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)
}
