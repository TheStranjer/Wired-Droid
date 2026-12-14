package zone.thewired.droid.protocol.activitypub.admin.wired

import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.AuthConfigField
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigSetting
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.ConnectedConfigField
import zone.thewired.droid.core.protocol.admin.FederationConfigField
import zone.thewired.droid.core.protocol.admin.InstanceConfigField
import zone.thewired.droid.core.protocol.admin.LimitConfigField
import zone.thewired.droid.core.protocol.admin.MrfConfigField
import zone.thewired.droid.core.protocol.admin.PeerCrawlConfigField
import zone.thewired.droid.core.protocol.admin.RegistrationConfigField
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.valueOrNull
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.admin.pleroma.ConfigTestFields.TestField
import zone.thewired.droid.protocol.activitypub.admin.pleroma.DIALECT_CONFIG_FIELDS
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdminConfig
import zone.thewired.droid.protocol.activitypub.admin.pleroma.TEST_FIELDS
import zone.thewired.droid.protocol.activitypub.admin.pleroma.WireField
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Where the config is read and written. */
private const val CONFIG = "/api/v1/pleroma/admin/config"

class WiredAdminConfigTest {
    @Test
    fun `a domain with its reason is sent as a plain pair`() =
        runTest {
            val mock = answering("config-wired.json")
            val reject =
                ConfigValue.Items(
                    listOf(
                        ConfigValue.Tuple(listOf(ConfigValue.Text("spam.example"), ConfigValue.Text("spam"))),
                        ConfigValue.Text("bad.example"),
                    ),
                )

            val snapshot = configOf(mock).save(mapOf(TestField.Reject to reject)).snapshot()

            assertFalse(snapshot.isRebootNeeded)
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":mrf_simple",""" +
                        """"value":[{"tuple":[":reject",[["spam.example","spam"],"bad.example"]]}]}]}""",
                ),
                json(assertIs<TextContent>(mock.requests.first().body).text),
            )
        }

    @Test
    fun `wired's plain pairs read as a domain with its reason`() =
        runTest {
            val snapshot = configOf(answering("config-wired.json")).config().snapshot()

            assertEquals(
                ConfigValue.Items(
                    listOf(
                        ConfigValue.Items(listOf(ConfigValue.Text("spam.example"), ConfigValue.Text("spam"))),
                        ConfigValue.Text("bad.example"),
                    ),
                ),
                snapshot.value(TestField.Reject),
            )
            assertEquals(ConfigValue.Decimal(0.1), snapshot.value(TestField.Ratio))
            assertEquals(ConfigValue.Text("Wired"), snapshot.value(TestField.Name))
            assertTrue(snapshot.settings[TestField.Name]?.isStored == true)
            assertFalse(TestField.Missing in snapshot.settings)
        }

    @Test
    fun `a key wired does not allow is a server error`() =
        runTest {
            val mock = answering("config-not-allowed-wired.json", HttpStatusCode.BadRequest)

            assertEquals(
                Outcome.Failure(SessionError.Server(400, "Config not allowed: :pleroma/:media_proxy")),
                configOf(mock).config(),
            )
        }

    @Test
    fun `a value wired rejects carries its message`() =
        runTest {
            val mock = answering("config-invalid-wired.json", HttpStatusCode.UnprocessableEntity)

            assertEquals(
                Outcome.Failure(SessionError.Server(422, "hourly_budget must be an integer between 0 and 10000")),
                configOf(mock).save(mapOf(TestField.Name to ConfigValue.Text("x"))),
            )
        }

    @Test
    fun `wired answers its instance fields`() =
        runTest {
            val config =
                PleromaAdminConfig(
                    api = answering("config-wired.json").client,
                    codec = WIRED_CONFIG_CODEC,
                    fields = WIRED_CONFIG_FIELDS,
                    isPathRequired = true,
                )

            val settings = config.config().snapshot().settings

            assertTrue(InstanceConfigField.Name in settings)
            assertTrue(RegistrationConfigField.Open in settings)
            assertFalse(InstanceConfigField.SignedOutLocalPosts in settings)
        }

    @Test
    fun `wired answers its own token lifetimes`() =
        runTest {
            val wired = authSettings(WIRED_CONFIG_FIELDS)

            assertEquals(ConfigValue.Whole(3600), wired[AuthConfigField.AdminTokenLifetime]?.value)
            assertEquals(ConfigValue.Whole(5000), wired[LimitConfigField.PostLength]?.value)
            assertFalse(AuthConfigField.TokenLifetime in wired)
            val dialect = authSettings(DIALECT_CONFIG_FIELDS)
            assertFalse(AuthConfigField.AdminTokenLifetime in dialect)
            assertFalse(AuthConfigField.BotTokenLifetime in dialect)
            assertFalse(AuthConfigField.UserTokenLifetime in dialect)
        }

    @Test
    fun `wired's policies read as bare names`() =
        runTest {
            val settings = wiredOver(answering("config-wired-mrf.json")).config().snapshot().settings

            assertEquals(texts("simple", "object_age"), settings[MrfConfigField.Policies]?.value)
            assertFalse("hashtag" in settings[MrfConfigField.Policies]?.options.orEmpty())
            assertEquals(texts("delist", "strip_followers"), settings[MrfConfigField.AgeActions]?.value)
            assertEquals(
                ConfigValue.Items(listOf(texts("pattern", "replacement"))),
                settings[MrfConfigField.KeywordReplace]?.value,
            )
            assertFalse(FederationConfigField.Federating in settings)
        }

    @Test
    fun `wired's policies are written as bare names and pairs as plain arrays`() =
        runTest {
            val mock = answering("config-wired-mrf.json")
            val blocked = ConfigValue.Tuple(listOf(ConfigValue.Text("x.example"), ConfigValue.Text("why")))

            val values =
                mapOf<ConfigField, ConfigValue>(
                    MrfConfigField.Policies to texts("keyword"),
                    MrfConfigField.Reject to ConfigValue.Items(listOf(blocked)),
                )

            val saved = wiredOver(mock).save(values).snapshot()

            assertFalse(saved.isRebootNeeded)
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":mrf",""" +
                        """"value":[{"tuple":[":policies",["keyword"]]}]},""" +
                        """{"group":":pleroma","key":":mrf_simple",""" +
                        """"value":[{"tuple":[":reject",[["x.example","why"]]]}]}]}""",
                ),
                json(assertIs<TextContent>(mock.requests.first().body).text),
            )
        }

    @Test
    fun `wired answers the crawl settings`() =
        runTest {
            val settings = wiredOver(answering("config-wired-crawl.json")).config().snapshot().settings

            assertTrue(settings.keys.containsAll(PeerCrawlConfigField.entries))
            assertEquals(ConfigValue.Whole(120), settings[PeerCrawlConfigField.HourlyBudget]?.value)
            assertEquals(ConfigValue.Decimal(0.1), settings[PeerCrawlConfigField.RefreshSampleRatio]?.value)
        }

    @Test
    fun `a crawl budget change is written under wired's group`() =
        runTest {
            val mock = answering("config-wired-crawl.json")

            val values = mapOf<ConfigField, ConfigValue>(PeerCrawlConfigField.HourlyBudget to ConfigValue.Whole(60))

            val saved = wiredOver(mock).save(values).snapshot()

            assertFalse(saved.isRebootNeeded)
            assertEquals(
                json(
                    """{"configs":[{"group":":wired","key":":peer_crawl",""" +
                        """"value":[{"tuple":[":hourly_budget",60]}]}]}""",
                ),
                json(assertIs<TextContent>(mock.requests.first().body).text),
            )
        }

    @Test
    fun `the dialect has no crawl settings`() =
        runTest {
            val config =
                PleromaAdminConfig(
                    api = answering("config-wired-crawl.json").client,
                    codec = WIRED_CONFIG_CODEC,
                    fields = DIALECT_CONFIG_FIELDS,
                    isPathRequired = true,
                )

            val settings = config.config().snapshot().settings

            assertFalse(PeerCrawlConfigField.entries.any { it in settings })
        }

    @Test
    fun `wired answers the connected settings`() =
        runTest {
            val settings = wiredOver(answering("config-wired-connected.json")).config().snapshot().settings

            val mode = settings[ConnectedConfigField.Mode]
            assertEquals(ConfigValue.Text("crawl"), mode?.value)
            assertEquals(listOf("off", "passive", "crawl"), mode?.options)
            assertEquals(ConfigValue.Flag(true), settings[ConnectedConfigField.TextEmbeddings]?.value)
            assertTrue(mode?.isStored == true)
            assertFalse(settings[ConnectedConfigField.TextEmbeddings]?.isStored != false)
        }

    @Test
    fun `a mode change is written as a plain string under wired's connected key`() =
        runTest {
            val mock = answering("config-wired-connected.json")

            val values = mapOf<ConfigField, ConfigValue>(ConnectedConfigField.Mode to ConfigValue.Text("off"))

            val saved = wiredOver(mock).save(values).snapshot()

            assertFalse(saved.isRebootNeeded)
            assertEquals(
                json("""{"configs":[{"group":":wired","key":":connected","value":[{"tuple":[":mode","off"]}]}]}"""),
                json(assertIs<TextContent>(mock.requests.first().body).text),
            )
        }

    @Test
    fun `the dialect has no connected settings`() =
        runTest {
            val config =
                PleromaAdminConfig(
                    api = answering("config-wired-connected.json").client,
                    codec = WIRED_CONFIG_CODEC,
                    fields = DIALECT_CONFIG_FIELDS,
                    isPathRequired = true,
                )

            val settings = config.config().snapshot().settings

            assertFalse(ConnectedConfigField.entries.any { it in settings })
        }

    /** The config API over [mock] as Wired spells it, with Wired's own fields. */
    private fun wiredOver(mock: MockApi): PleromaAdminConfig =
        PleromaAdminConfig(
            api = mock.client,
            codec = WIRED_CONFIG_CODEC,
            fields = WIRED_CONFIG_FIELDS,
            isPathRequired = true,
        )

    /** A list of the texts [values]. */
    private fun texts(vararg values: String): ConfigValue = ConfigValue.Items(values.map { ConfigValue.Text(it) })

    /** What Wired's answer about sign-in and limits holds of [fields]. */
    private suspend fun authSettings(fields: Map<ConfigField, WireField>): Map<ConfigField, ConfigSetting> =
        PleromaAdminConfig(
            api = answering("config-wired-auth.json").client,
            codec = WIRED_CONFIG_CODEC,
            fields = fields,
            isPathRequired = true,
        ).config().snapshot().settings

    /** The config API over [mock] as Wired spells it, with the test fields. */
    private fun configOf(mock: MockApi): PleromaAdminConfig =
        PleromaAdminConfig(
            api = mock.client,
            codec = WIRED_CONFIG_CODEC,
            fields = TEST_FIELDS,
            isPathRequired = true,
        )

    /** A server answering the config path with the fixture [name] and [status]. */
    private fun answering(
        name: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): MockApi = MockApi(mapOf(CONFIG to MockAnswer(Fixtures.read("api/admin/$name"), status)))

    /** The snapshot of a call that worked. */
    private fun Outcome<AdminConfigSnapshot>.snapshot(): AdminConfigSnapshot = valueOrNull() ?: error("failed: $this")

    /** The value the snapshot holds for [field]. */
    private fun AdminConfigSnapshot.value(field: TestField): ConfigValue = settings[field]?.value ?: error("no $field")

    /** [text] parsed. */
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)
}
