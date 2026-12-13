package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.AdminConfigSnapshot
import zone.thewired.droid.core.protocol.admin.AuthConfigField
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.admin.LimitConfigField
import zone.thewired.droid.core.protocol.admin.RateConfigField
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

/** The token lifetimes the dialect does not have. */
private val WIRED_LIFETIMES: List<ConfigField> =
    listOf(
        AuthConfigField.AdminTokenLifetime,
        AuthConfigField.BotTokenLifetime,
        AuthConfigField.UserTokenLifetime,
    )

/** Tests where the dialect keeps the settings of the sign-in, limits and rate limits tabs. */
class AuthWireFieldsTest {
    @Test
    fun `every dialect sign-in limit and rate field reads`() =
        runTest {
            val settings = configOf(answering()).config().snapshot().settings
            val expected: List<ConfigField> =
                AuthConfigField.entries + LimitConfigField.entries + RateConfigField.entries - WIRED_LIFETIMES.toSet()

            assertTrue(settings.keys.containsAll(expected))
            assertFalse(WIRED_LIFETIMES.any { it in settings })
        }

    @Test
    fun `rates read as one or two limits`() =
        runTest {
            val snapshot = configOf(answering()).config().snapshot()

            assertEquals(
                ConfigValue.Items(listOf(limit(1000, 10), limit(1000, 30))),
                snapshot.value(RateConfigField.Search),
            )
            assertEquals(limit(60_000, 15), snapshot.value(RateConfigField.Authentication))
        }

    @Test
    fun `nested two-factor settings are written under their parent`() =
        runTest {
            assertEquals(
                json(
                    """{"configs":[{"group":":pleroma","key":":instance",""" +
                        """"value":[{"tuple":[":multi_factor_authentication",""" +
                        """[{"tuple":[":totp",[{"tuple":[":digits",8]}]]}]]}]}]}""",
                ),
                posted(AuthConfigField.TotpDigits, ConfigValue.Whole(8)),
            )
        }

    @Test
    fun `an unlimited rate is written as null`() =
        runTest {
            assertEquals(
                json("""{"configs":[{"group":":pleroma","key":":rate_limit","value":[{"tuple":[":search",null]}]}]}"""),
                posted(RateConfigField.Search, ConfigValue.Empty),
            )
        }

    /** The body posted when [field] is saved as [value]. */
    private suspend fun posted(
        field: ConfigField,
        value: ConfigValue,
    ): JsonElement {
        val mock = answering()
        val saved = configOf(mock).save(mapOf(field to value)).snapshot()
        assertFalse(saved.isRebootNeeded)
        return json(assertIs<TextContent>(mock.requests.first().body).text)
    }

    /** A server answering with every setting of the three tabs. */
    private fun answering(): MockApi =
        MockApi(mapOf(CONFIG to MockAnswer(Fixtures.read("api/admin/config-pleroma-auth.json"))))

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

    /** The value the snapshot holds for [field]. */
    private fun AdminConfigSnapshot.value(field: ConfigField): ConfigValue =
        settings[field]?.value ?: error("no $field")

    /** A limit of [requests] per [window] milliseconds, as the dialect's tuple reads. */
    private fun limit(
        window: Long,
        requests: Long,
    ): ConfigValue = ConfigValue.Tuple(listOf(ConfigValue.Whole(window), ConfigValue.Whole(requests)))

    /** [text] parsed. */
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)
}
