package zone.thewired.droid.protocol.activitypub.admin

import io.ktor.client.HttpClient
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.mockHttpClient
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.nodeinfo.NodeInfoClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FamilyLookupTest {
    /** Serves the recorded NodeInfo fixture [name] for the server [host]. */
    private fun recorded(
        name: String,
        host: String,
    ): HttpClient {
        val links = Fixtures.read("nodeinfo/$name.links.json")
        val document = Fixtures.read("nodeinfo/$name.nodeinfo.json")
        val hrefs = Regex(""""href":\s*"([^"]+)"""").findAll(links).map { it.groupValues[1] }
        return mockHttpClient(
            mapOf("https://$host/.well-known/nodeinfo" to links) + hrefs.associateWith { document },
        )
    }

    /** The family found for the server [host] behind [http]. */
    private suspend fun family(
        http: HttpClient,
        host: String,
    ): Outcome<BackendFamily> = NodeInfoClient(http).family(ServerAddress(host))

    @Test
    fun `each known software maps to its family`() =
        runTest {
            val expected =
                mapOf(
                    "wired1" to BackendFamily.Wired,
                    "pleroma" to BackendFamily.Pleroma,
                    "akkoma" to BackendFamily.Akkoma,
                    "mastodon" to BackendFamily.Mastodon,
                )
            expected.forEach { (name, software) ->
                assertEquals(Outcome.Success(software), family(recorded(name, "$name.test"), "$name.test"))
            }
        }

    @Test
    fun `an unknown software is unsupported`() =
        runTest {
            val result = family(recorded("misskey", "misskey.test"), "misskey.test")

            assertEquals(Outcome.Failure(SessionError.Unsupported(null)), result)
        }

    @Test
    fun `an unreachable server is a network failure`() =
        runTest {
            val result = family(mockHttpClient(emptyMap()), "gone.test")

            assertIs<SessionError.Network>(assertIs<Outcome.Failure>(result).error)
        }
}
