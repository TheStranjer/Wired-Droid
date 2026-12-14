package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.admin.pleroma.ConfigTestFields.TestField
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Where the config is read and written. */
private const val CONFIG = "/api/v1/pleroma/admin/config"

class PleromaAdminConfigTest {
    @Test
    fun `config reads the known fields from the server`() =
        runTest {
            val mock = answering(CONFIG, "config-pleroma.json")

            val snapshot = configOf(mock).config().snapshot()

            assertEquals(ConfigValue.Text("Hyperborea"), snapshot.value(TestField.Name))
            assertTrue(snapshot.isStored(TestField.Name))
            assertEquals(ConfigValue.Whole(5000), snapshot.value(TestField.Limit))
            assertFalse(snapshot.isStored(TestField.Limit))
            assertEquals(ConfigValue.Flag(true), snapshot.value(TestField.Redirect))
            assertEquals(ConfigValue.Text("local"), snapshot.value(TestField.Uploader))
            assertEquals(
                items(
                    ConfigValue.Tuple(listOf(ConfigValue.Text("spam.example"), ConfigValue.Text("spam"))),
                    ConfigValue.Text("bad.example"),
                ),
                snapshot.value(TestField.Reject),
            )
            assertEquals(items(rate(1000, 10), rate(1000, 30)), snapshot.value(TestField.Search))
            assertEquals(ConfigValue.Empty, snapshot.value(TestField.Missing))
            assertFalse(TestField.Absent in snapshot.settings)
            assertEquals(CONFIG, mock.path())
        }

    @Test
    fun `a server that keeps its config in a file is unsupported`() =
        runTest {
            val refusal = answer("config-file-only-pleroma.json", HttpStatusCode.BadRequest)
            val config = configOf(MockApi(mapOf(CONFIG to refusal, "$CONFIG/descriptions" to refusal)))
            val unsupported = Outcome.Failure(SessionError.Unsupported(Capability.AdminConfig))

            assertEquals(unsupported, config.config())
            assertEquals(unsupported, config.descriptions())
            assertEquals(unsupported, config.save(mapOf(TestField.Name to ConfigValue.Text("x"))))
        }

    @Test
    fun `another server error stays a server error`() =
        runTest {
            val crash = MockAnswer("""{"error":"boom"}""", HttpStatusCode.InternalServerError)
            val refusal = MockAnswer("""{"error":"Config not allowed: :pleroma/:x"}""", HttpStatusCode.BadRequest)

            assertEquals(
                Outcome.Failure(SessionError.Server(500, "boom")),
                configOf(MockApi(mapOf(CONFIG to crash))).config(),
            )
            assertEquals(
                Outcome.Failure(SessionError.Server(400, "Config not allowed: :pleroma/:x")),
                configOf(MockApi(mapOf(CONFIG to refusal))).config(),
            )
        }

    @Test
    fun `saving posts the changed subkeys and reads the config again`() =
        runTest {
            val mock = answering(CONFIG, "config-pleroma-saved.json")

            val snapshot = configOf(mock).save(mapOf(TestField.Name to ConfigValue.Text("Hyperborea 2"))).snapshot()

            assertEquals(listOf(HttpMethod.Post, HttpMethod.Get), mock.requests.map { it.method })
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":instance",""" +
                        """"value":[{"tuple":[":name","Hyperborea 2"]}]}]}""",
                ),
                posted(mock),
            )
            assertTrue(snapshot.isRebootNeeded)
        }

    @Test
    fun `a failed save does not read again`() =
        runTest {
            val mock = MockApi(mapOf(CONFIG to MockAnswer("", HttpStatusCode.Forbidden)))

            val outcome = configOf(mock).save(mapOf(TestField.Name to ConfigValue.Text("x")))

            assertEquals(Outcome.Failure(SessionError.Forbidden), outcome)
            assertEquals(1, mock.requests.size)
        }

    @Test
    fun `resetting posts a delete of the subkeys and reads again`() =
        runTest {
            val mock = answering(CONFIG, "config-pleroma.json")

            val snapshot = configOf(mock).reset(setOf(TestField.Name)).snapshot()

            assertEquals(listOf(HttpMethod.Post, HttpMethod.Get), mock.requests.map { it.method })
            assertEquals(
                json("""{"configs":[{"group":":pleroma","key":":instance","delete":true,"subkeys":[":name"]}]}"""),
                posted(mock),
            )
            assertEquals(ConfigValue.Text("Hyperborea"), snapshot.value(TestField.Name))
        }

    @Test
    fun `descriptions read the server's help text`() =
        runTest {
            val mock = answering("$CONFIG/descriptions", "config-descriptions-pleroma.json")

            val outcome = configOf(mock).descriptions()

            assertEquals(
                Outcome.Success(
                    mapOf<ConfigField, String>(
                        TestField.Name to "Name of the instance",
                        TestField.Limit to "Posts character limit",
                    ),
                ),
                outcome,
            )
            assertEquals("$CONFIG/descriptions", mock.path())
        }

    @Test
    fun `need reboot reads the flag`() =
        runTest {
            val mock = answering("/api/v1/pleroma/admin/need_reboot", "need-reboot-pleroma.json")

            assertEquals(Outcome.Success(true), configOf(mock).needsReboot())
            assertEquals("/api/v1/pleroma/admin/need_reboot", mock.path())
        }

    @Test
    fun `restart calls the restart endpoint`() =
        runTest {
            val mock = answering("/api/v1/pleroma/admin/restart", "restart-pleroma.json")

            assertEquals(Outcome.Success(Unit), configOf(mock).restart())
            assertEquals("/api/v1/pleroma/admin/restart", mock.path())
        }

    /** The config API over [mock] with the test fields. */
    private fun configOf(mock: MockApi): PleromaAdminConfig =
        PleromaAdminConfig(
            api = mock.client,
            codec = DialectConfigCodec.PLEROMA,
            fields = TEST_FIELDS,
            isPathRequired = false,
        )

    /** The fixture [name] as an answer with [status]. */
    private fun answer(
        name: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): MockAnswer = MockAnswer(Fixtures.read("api/admin/$name"), status)

    /** A server answering [path] with the fixture [name]. */
    private fun answering(
        path: String,
        name: String,
    ): MockApi = MockApi(mapOf(path to answer(name)))

    /** The snapshot of a call that worked. */
    private fun Outcome<AdminConfigSnapshot>.snapshot(): AdminConfigSnapshot = valueOrNull() ?: error("failed: $this")

    /** The value the snapshot holds for [field]. */
    private fun AdminConfigSnapshot.value(field: TestField): ConfigValue = settings[field]?.value ?: error("no $field")

    /** Whether the snapshot says an admin stored [field]. */
    private fun AdminConfigSnapshot.isStored(field: TestField): Boolean =
        settings[field]?.isStored ?: error("no $field")

    /** A list of [values]. */
    private fun items(vararg values: ConfigValue): ConfigValue = ConfigValue.Items(values.toList())

    /** A rate limit of [limit] calls per [window]. */
    private fun rate(
        window: Long,
        limit: Long,
    ): ConfigValue = ConfigValue.Tuple(listOf(ConfigValue.Whole(window), ConfigValue.Whole(limit)))

    /** [text] parsed. */
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)

    /** The body of the first request [mock] received. */
    private fun posted(mock: MockApi): JsonElement = json(assertIs<TextContent>(mock.requests.first().body).text)
}
