package zone.thewired.droid.protocol.activitypub

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.mockHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DelegatedDetectionTest {
    private val messages = mutableListOf<String>()
    private val nodeInfo = Fixtures.read("nodeinfo/wired1.nodeinfo.json")

    private suspend fun detect(
        routes: Map<String, String>,
        host: String,
    ): Detection =
        ActivityPubAdapter(mockHttpClient(routes), LogSink { _, _, message -> messages += message })
            .detect(ServerAddress(host))

    private fun links(href: String): String =
        """{"links":[{"rel":"http://nodeinfo.diaspora.software/ns/schema/2.1","href":"$href"}]}"""

    @Test
    fun `a domain whose discovery lives elsewhere signs in to the host it delegates to`() =
        runTest {
            val detection =
                detect(
                    mapOf(
                        "https://hyperborea.news/.well-known/nodeinfo" to
                            links("https://fedi.hyperborea.news/nodeinfo/2.1.json"),
                        "https://fedi.hyperborea.news/nodeinfo/2.1.json" to nodeInfo,
                        "https://fedi.hyperborea.news/api/v2/instance" to Fixtures.read("instance/partial-v2.json"),
                    ),
                    "hyperborea.news",
                )
            val supported = assertIs<Detection.Supported>(detection)
            assertEquals(ServerAddress("fedi.hyperborea.news"), supported.server)
            assertEquals(2000, supported.limits.maxCharacters)
            assertEquals(listOf("detect: hyperborea.news delegates to fedi.hyperborea.news"), messages)
        }

    @Test
    fun `a server that links its own host keeps the probed server and says nothing`() =
        runTest {
            val detection =
                detect(
                    mapOf(
                        "https://wired1.test/.well-known/nodeinfo" to links("https://wired1.test/nodeinfo/2.1.json"),
                        "https://wired1.test/nodeinfo/2.1.json" to nodeInfo,
                    ),
                    "wired1.test",
                )
            assertEquals(ServerAddress("wired1.test"), assertIs<Detection.Supported>(detection).server)
            assertEquals(emptyList(), messages)
        }

    @Test
    fun `a link with a non default port keeps the port`() =
        runTest {
            val detection =
                detect(
                    mapOf(
                        "https://example.social/.well-known/nodeinfo" to
                            links("https://example.social:8443/nodeinfo/2.1.json"),
                        "https://example.social:8443/nodeinfo/2.1.json" to nodeInfo,
                    ),
                    "example.social",
                )
            assertEquals(ServerAddress("example.social", 8443), assertIs<Detection.Supported>(detection).server)
        }

    @Test
    fun `a link that is not https keeps the probed server`() =
        runTest {
            val detection =
                detect(
                    mapOf(
                        "https://example.social/.well-known/nodeinfo" to links("http://other.test/nodeinfo/2.1.json"),
                        "http://other.test/nodeinfo/2.1.json" to nodeInfo,
                    ),
                    "example.social",
                )
            val supported = assertIs<Detection.Supported>(detection)
            assertEquals(ServerAddress("example.social"), supported.server)
            assertEquals(ServerLimits.DEFAULT, supported.limits)
        }

    @Test
    fun `a link with an unusable port is an unreachable server`() =
        runTest {
            val detection =
                detect(
                    mapOf(
                        "https://example.social/.well-known/nodeinfo" to links("https://example.social:abc/nodeinfo"),
                    ),
                    "example.social",
                )
            assertIs<UnsupportedReason.Unreachable>(assertIs<Detection.Unsupported>(detection).reason)
        }
}
