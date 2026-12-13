package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.InstanceConfigField
import zone.thewired.droid.core.protocol.admin.RegistrationConfigField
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

/** Tests where the dialect keeps the settings of the instance and registrations tabs. */
class InstanceWireFieldsTest {
    @Test
    fun `every instance and registration field reads from the dialect`() =
        runTest {
            val settings = configOf(answering()).config().snapshot().settings

            assertTrue(settings.keys.containsAll(InstanceConfigField.entries + RegistrationConfigField.entries))
        }

    @Test
    fun `instance choices read as option names`() =
        runTest {
            val snapshot = configOf(answering()).config().snapshot()

            assertEquals(text("unauthenticated"), snapshot.value(InstanceConfigField.LocalContentOnly))
            assertEquals(text("no"), snapshot.value(InstanceConfigField.SignedOutLocalTimeline))
            assertEquals(text("if_private"), snapshot.value(InstanceConfigField.SignedOutRemoteProfiles))
            assertEquals(text("native"), snapshot.value(RegistrationConfigField.CaptchaMethod))
            assertEquals(
                ConfigValue.Items(listOf(text("opengraph"), text("twitter_card"))),
                snapshot.value(InstanceConfigField.MetadataProviders),
            )
            assertEquals(
                ConfigValue.Tuple(listOf(text("Hyperborea"), text("admin@hyperborea.news"))),
                snapshot.value(RegistrationConfigField.WelcomeEmailSender),
            )
            assertEquals(ConfigValue.Empty, snapshot.value(RegistrationConfigField.WelcomeMessageSender))
        }

    @Test
    fun `a welcome message change is written under its group`() =
        runTest {
            val mock = answering()

            val saved = configOf(mock).save(mapOf(RegistrationConfigField.WelcomeMessageText to text("hi"))).snapshot()

            assertFalse(saved.isRebootNeeded)
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":welcome",""" +
                        """"value":[{"tuple":[":direct_message",[{"tuple":[":message","hi"]}]]}]}]}""",
                ),
                posted(mock),
            )
        }

    @Test
    fun `signed-out access is written as the dialect's switch`() =
        runTest {
            assertEquals(switched(JsonPrimitive(":if_instance_is_private")), savedLocalPosts("if_private"))
            assertEquals(switched(JsonPrimitive(true)), savedLocalPosts("yes"))
        }

    /** The body posted when signed-out access to local posts is saved as [option]. */
    private suspend fun savedLocalPosts(option: String): JsonElement {
        val mock = answering()
        val saved = configOf(mock).save(mapOf(InstanceConfigField.SignedOutLocalPosts to text(option))).snapshot()
        assertFalse(saved.isRebootNeeded)
        return posted(mock)
    }

    /** The body that sets signed-out access to local posts to the JSON [value]. */
    private fun switched(value: JsonPrimitive): JsonElement =
        json(
            """{"configs":[{"group":":pleroma","key":":restrict_unauthenticated",""" +
                """"value":[{"tuple":[":activities",[{"tuple":[":local",$value]}]]}]}]}""",
        )

    /** A server answering with every setting of the two tabs. */
    private fun answering(): MockApi =
        MockApi(mapOf(CONFIG to MockAnswer(Fixtures.read("api/admin/config-pleroma-instance.json"))))

    /** The config API over [mock] with the dialect's own fields. */
    private fun configOf(mock: MockApi): PleromaAdminConfig =
        PleromaAdminConfig(
            api = mock.client,
            codec = DialectConfigCodec.PLEROMA,
            fields = DIALECT_CONFIG_FIELDS,
            isPathRequired = false,
        )

    /** The snapshot of a call that worked. */
    private fun Outcome<AdminConfigSnapshot>.snapshot(): AdminConfigSnapshot = valueOrNull() ?: error("failed: $this")

    /** The value the snapshot holds for [field]. */
    private fun AdminConfigSnapshot.value(field: ConfigField): ConfigValue =
        settings[field]?.value ?: error("no $field")

    /** The text value [value]. */
    private fun text(value: String): ConfigValue = ConfigValue.Text(value)

    /** [text] parsed. */
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)

    /** The body of the first request [mock] received. */
    private fun posted(mock: MockApi): JsonElement = json(assertIs<TextContent>(mock.requests.first().body).text)
}
