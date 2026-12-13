package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ActivityPubDiscoveryTest {
    private val tuned =
        ConnectedWeights(
            affinity = 1.5,
            socialProof = 1.0,
            velocity = 0.5,
            tagAffinity = 2.0,
            replies = 1.0,
            exploration = 0.3,
            outOfNetwork = 0.6,
            content = 1.2,
            visual = 0.8,
        )

    private fun fixture(name: String): String = Fixtures.read("api/$name.json")

    private fun discovery(
        answers: Map<String, MockAnswer>,
        capabilities: Capabilities =
            Capabilities(setOf(Capability.ConnectedTimeline, Capability.TrendingPosts)),
    ): Pair<MockApi, ActivityPubDiscovery> {
        val server = MockApi(answers)
        return server to ActivityPubDiscovery(server.client, capabilities)
    }

    @Test
    fun `show less posts the status id as JSON`() =
        runTest {
            val (server, api) = discovery(mapOf(SHOW_LESS to MockAnswer("{}")))
            assertEquals(Outcome.Success(Unit), api.showLess("113600000000000001"))
            val request = server.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(SHOW_LESS, server.path())
            assertEquals("""{"status_id":"113600000000000001"}""", assertIs<TextContent>(request.body).text)
        }

    @Test
    fun `show less of an unknown post is not found`() =
        runTest {
            val answer = MockAnswer(body = """{"error":"Record not found"}""", status = HttpStatusCode.NotFound)
            val (_, api) = discovery(mapOf(SHOW_LESS to answer))
            assertEquals(Outcome.Failure(SessionError.NotFound), api.showLess("1"))
        }

    @Test
    fun `reads the weights`() =
        runTest {
            val (server, api) = discovery(mapOf(WEIGHTS to MockAnswer(fixture("connected-weights"))))
            assertEquals(Outcome.Success(tuned), api.connectedWeights())
            assertEquals(HttpMethod.Get, server.requests.single().method)
        }

    @Test
    fun `reads the content and visual weights`() =
        runTest {
            val (_, api) = discovery(mapOf(WEIGHTS to MockAnswer(fixture("connected-weights"))))
            val weights = assertIs<Outcome.Success<ConnectedWeights>>(api.connectedWeights()).value
            assertEquals(1.2, weights.content)
            assertEquals(0.8, weights.visual)
        }

    @Test
    fun `a server without likeness weights reads them as the default`() =
        runTest {
            val (_, api) = discovery(mapOf(WEIGHTS to MockAnswer(fixture("connected-weights-early"))))
            val weights = assertIs<Outcome.Success<ConnectedWeights>>(api.connectedWeights()).value
            assertEquals(1.0, weights.content)
            assertEquals(1.0, weights.visual)
        }

    @Test
    fun `saves every weight and keeps the server's answer`() =
        runTest {
            val (server, api) = discovery(mapOf(WEIGHTS to MockAnswer(fixture("connected-weights"))))
            assertEquals(Outcome.Success(tuned), api.saveConnectedWeights(ConnectedWeights()))
            val request = server.requests.single()
            assertEquals(HttpMethod.Put, request.method)
            val expected =
                """{"affinity":1.0,"social_proof":1.0,"velocity":1.0,"tag_affinity":1.0,""" +
                    """"replies":1.0,"exploration":0.2,"out_of_network":0.7,"content":1.0,"visual":1.0}"""
            assertEquals(
                ApiJson.parseToJsonElement(expected),
                ApiJson.parseToJsonElement(assertIs<TextContent>(request.body).text),
            )
        }

    @Test
    fun `an out of range weight fails with the server's message`() =
        runTest {
            val answer =
                MockAnswer(
                    body = """{"error":"exploration must be between 0 and 0.5"}""",
                    status = HttpStatusCode.UnprocessableEntity,
                )
            val (_, api) = discovery(mapOf(WEIGHTS to answer))
            val expected = SessionError.Server(status = 422, message = "exploration must be between 0 and 0.5")
            assertEquals(Outcome.Failure(expected), api.saveConnectedWeights(ConnectedWeights(exploration = 0.9)))
        }

    @Test
    fun `trending tags of both server families map to the same names`() =
        runTest {
            listOf("trends-tags-mastodon", "trends-tags-wired").forEach { name ->
                val (server, api) = discovery(mapOf(TRENDS to MockAnswer(fixture(name))))
                assertEquals(Outcome.Success(listOf("frieren", "lain")), api.trendingTags())
                assertEquals("20", server.parameters()["limit"])
            }
        }

    @Test
    fun `reads the followed tags`() =
        runTest {
            val (server, api) = discovery(mapOf(FOLLOWED to MockAnswer(fixture("followed-tags"))))
            assertEquals(Outcome.Success(listOf("frieren", "synthwave")), api.followedTags())
            assertEquals("40", server.parameters()["limit"])
        }

    @Test
    fun `follows a tag by its encoded name`() =
        runTest {
            val path = "/api/v1/tags/caf%C3%A9/follow"
            val (server, api) =
                discovery(mapOf(path to MockAnswer("""{"name":"café","url":"","following":true}""")))
            assertEquals(Outcome.Success(Unit), api.followTag("café"))
            assertEquals(HttpMethod.Post, server.requests.single().method)
        }

    @Test
    fun `a server without them refuses connected and trend calls without a request`() =
        runTest {
            val (server, api) = discovery(emptyMap(), Capabilities.NONE)
            val noConnected = Outcome.Failure(SessionError.Unsupported(capability = Capability.ConnectedTimeline))
            assertEquals(noConnected, api.showLess("1"))
            assertEquals(noConnected, api.connectedWeights())
            assertEquals(noConnected, api.saveConnectedWeights(ConnectedWeights()))
            assertEquals(
                Outcome.Failure(SessionError.Unsupported(capability = Capability.TrendingPosts)),
                api.trendingTags(),
            )
            assertTrue(server.requests.isEmpty())
        }

    private companion object {
        const val SHOW_LESS = "/api/v1/wired/timelines/connected/show_less"
        const val WEIGHTS = "/api/v1/wired/timelines/connected/weights"
        const val TRENDS = "/api/v1/trends/tags"
        const val FOLLOWED = "/api/v1/followed_tags"
    }
}
