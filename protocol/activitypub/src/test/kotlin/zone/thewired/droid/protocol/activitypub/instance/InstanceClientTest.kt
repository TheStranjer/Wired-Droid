package zone.thewired.droid.protocol.activitypub.instance

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.mockHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals

class InstanceClientTest {
    private val server = ServerAddress("x.test")
    private val v2Url = "https://x.test/api/v2/instance"
    private val v1Url = "https://x.test/api/v1/instance"

    private suspend fun limits(routes: Map<String, String>): ServerLimits =
        InstanceClient(mockHttpClient(routes)).limits(server)

    @Test
    fun `the v2 document is used when present`() =
        runTest {
            val result = limits(mapOf(v2Url to Fixtures.read("instance/mastodon-v2.json")))
            assertEquals(MASTODON_V2_LIMITS, result)
        }

    @Test
    fun `the v1 configuration is used when v2 is missing`() =
        runTest {
            val result = limits(mapOf(v1Url to Fixtures.read("instance/mastodon-v2.json")))
            assertEquals(MASTODON_V2_LIMITS, result)
        }

    @Test
    fun `v1 max_toot_chars and poll_limits are used without a configuration`() =
        runTest {
            val result = limits(mapOf(v1Url to Fixtures.read("instance/pleroma-v1.json")))
            val expected =
                ServerLimits.DEFAULT.copy(
                    maxCharacters = 5000,
                    maxPollOptions = 20,
                    maxPollOptionCharacters = 200,
                    minPollExpirationSeconds = 0,
                    maxPollExpirationSeconds = 31_536_000,
                )
            assertEquals(expected, result)
        }

    @Test
    fun `a v1 document with only max_toot_chars gets the default poll shape`() =
        runTest {
            val result = limits(mapOf(v1Url to """{"max_toot_chars":3000}"""))
            assertEquals(ServerLimits.DEFAULT.copy(maxCharacters = 3000), result)
        }

    @Test
    fun `a v1 configuration wins over max_toot_chars`() =
        runTest {
            val result =
                limits(
                    mapOf(v1Url to """{"max_toot_chars":3000,"configuration":{"statuses":{"max_characters":700}}}"""),
                )
            assertEquals(ServerLimits.DEFAULT.copy(maxCharacters = 700), result)
        }

    @Test
    fun `a v1 configuration with empty sections takes the rest from the old fields`() =
        runTest {
            val body = """{"max_toot_chars":3500,"configuration":{"polls":{}},"poll_limits":{"max_options":9}}"""
            val result = limits(mapOf(v1Url to body))
            assertEquals(ServerLimits.DEFAULT.copy(maxCharacters = 3500, maxPollOptions = 9), result)
        }

    @Test
    fun `a v2 document with empty sections gives the defaults`() =
        runTest {
            assertEquals(ServerLimits.DEFAULT, limits(mapOf(v2Url to """{"configuration":{"polls":{}}}""")))
        }

    @Test
    fun `a v2 document without a configuration gives the defaults`() =
        runTest {
            assertEquals(ServerLimits.DEFAULT, limits(mapOf(v2Url to "{}")))
        }

    @Test
    fun `a partial v2 document fills the rest from the defaults`() =
        runTest {
            val result = limits(mapOf(v2Url to Fixtures.read("instance/partial-v2.json")))
            assertEquals(ServerLimits.DEFAULT.copy(maxCharacters = 2000), result)
        }

    @Test
    fun `both documents missing gives the defaults`() =
        runTest {
            assertEquals(ServerLimits.DEFAULT, limits(emptyMap()))
        }

    @Test
    fun `an unreadable v2 document falls to v1`() =
        runTest {
            val result = limits(mapOf(v2Url to "<html>", v1Url to Fixtures.read("instance/pleroma-v1.json")))
            assertEquals(5000, result.maxCharacters)
        }

    @Test
    fun `an unreadable v1 document gives the defaults`() =
        runTest {
            assertEquals(ServerLimits.DEFAULT, limits(mapOf(v1Url to "<html>")))
        }

    @Test
    fun `a network failure gives the defaults`() =
        runTest {
            val http = HttpClient(MockEngine { throw IOException("connection refused") })
            assertEquals(ServerLimits.DEFAULT, InstanceClient(http).limits(server))
        }

    private companion object {
        val MASTODON_V2_LIMITS =
            ServerLimits(
                maxCharacters = 1000,
                maxMediaAttachments = 6,
                maxPollOptions = 8,
                maxPollOptionCharacters = 80,
                minPollExpirationSeconds = 600,
                maxPollExpirationSeconds = 604_800,
            )
    }
}
