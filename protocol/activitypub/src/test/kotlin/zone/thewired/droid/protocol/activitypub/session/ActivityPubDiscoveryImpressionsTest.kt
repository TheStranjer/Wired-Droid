package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Impression
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The impression reports of [ActivityPubDiscovery]. */
class ActivityPubDiscoveryImpressionsTest {
    /** A discovery on a server that gives [answers] in turn, one per request. */
    private fun discovery(vararg answers: MockAnswer): Pair<MockApi, ActivityPubDiscovery> {
        val server = MockApi(answers = emptyMap(), inTurn = answers.toList())
        return server to ActivityPubDiscovery(server.client, Capabilities(setOf(Capability.ConnectedTimeline)))
    }

    /** An answer saying [count] impressions were accepted. */
    private fun accepted(count: Int): MockAnswer = MockAnswer("""{"accepted":$count}""")

    /** [count] impressions of different posts. */
    private fun impressions(count: Int): List<Impression> = List(count) { Impression("$it", 600L) }

    /** The text of the body [request] sent. */
    private fun body(request: HttpRequestData): String = assertIs<TextContent>(request.body).text

    /** How many impressions [request] carried. */
    private fun size(request: HttpRequestData): Int =
        Json
            .parseToJsonElement(body(request))
            .jsonObject
            .getValue("impressions")
            .jsonArray
            .size

    @Test
    fun `sends every field of an impression`() =
        runTest {
            val (server, api) = discovery(accepted(1))
            val impression = Impression(postId = "9", dwellMillis = 5_400L, isThreadOpened = true)

            assertEquals(Outcome.Success(1), api.reportImpressions(listOf(impression)))
            assertEquals(HttpMethod.Post, server.requests.single().method)
            assertEquals(IMPRESSIONS, server.path())
            val expected =
                """{"impressions":[{"status_id":"9","dwell_ms":5400,"opened_thread":true,""" +
                    """"opened_media":false,"opened_profile":false,"opened_link":false}]}"""
            assertEquals(expected, body(server.requests.single()))
        }

    @Test
    fun `each open is sent under its own key`() =
        runTest {
            val (server, api) = discovery(accepted(1))
            val impression =
                Impression(
                    postId = "9",
                    dwellMillis = 500L,
                    isMediaOpened = true,
                    isLinkOpened = true,
                )

            assertEquals(Outcome.Success(1), api.reportImpressions(listOf(impression)))
            val expected =
                """{"impressions":[{"status_id":"9","dwell_ms":500,"opened_thread":false,""" +
                    """"opened_media":true,"opened_profile":false,"opened_link":true}]}"""
            assertEquals(expected, body(server.requests.single()))
        }

    @Test
    fun `sends at most two hundred per request and adds up what was accepted`() =
        runTest {
            val (server, api) = discovery(accepted(200), accepted(199), accepted(50))

            assertEquals(Outcome.Success(449), api.reportImpressions(impressions(450)))
            assertEquals(listOf(200, 200, 50), server.requests.map { size(it) })
        }

    @Test
    fun `stops at the first refused request`() =
        runTest {
            val message = "impressions are only collected for readers who opted in to learning"
            val refusal = MockAnswer(body = """{"error":"$message"}""", status = HttpStatusCode.Forbidden)
            val (server, api) = discovery(refusal, accepted(200), accepted(50))

            assertIs<Outcome.Failure>(api.reportImpressions(impressions(450)))
            assertEquals(1, server.requests.size)
        }

    @Test
    fun `nothing to send makes no request`() =
        runTest {
            val (server, api) = discovery()

            assertEquals(Outcome.Success(0), api.reportImpressions(emptyList()))
            assertTrue(server.requests.isEmpty())
        }

    @Test
    fun `dwell is clamped to an hour`() =
        runTest {
            val (server, api) = discovery(accepted(2))

            val clamped = listOf(Impression("1", 9_000_000L), Impression("2", -5L))

            assertEquals(Outcome.Success(2), api.reportImpressions(clamped))
            val sent = body(server.requests.single())
            assertTrue(""""status_id":"1","dwell_ms":3600000,""" in sent, sent)
            assertTrue(""""status_id":"2","dwell_ms":0,""" in sent, sent)
        }

    @Test
    fun `servers without the Connected timeline take no impressions`() =
        runTest {
            val server = MockApi(emptyMap())
            val api = ActivityPubDiscovery(server.client, Capabilities.NONE)
            val noConnected = Outcome.Failure(SessionError.Unsupported(capability = Capability.ConnectedTimeline))

            assertEquals(noConnected, api.reportImpressions(impressions(1)))
            assertTrue(server.requests.isEmpty())
        }

    private companion object {
        /** The path of the impressions endpoint. */
        const val IMPRESSIONS = "/api/v1/wired/timelines/connected/impressions"
    }
}
