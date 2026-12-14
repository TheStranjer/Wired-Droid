package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The candidates for ranking on the phone of [ActivityPubDiscovery]. */
class ActivityPubDiscoveryCandidatesTest {
    /** A discovery on a Connected server that gives [answer] for the candidates. */
    private fun discovery(
        answer: MockAnswer = MockAnswer(body = Fixtures.read("api/connected-candidates.json")),
    ): Pair<MockApi, ActivityPubDiscovery> {
        val server = MockApi(mapOf(CANDIDATES to answer))
        return server to ActivityPubDiscovery(server.client, Capabilities(setOf(Capability.ConnectedTimeline)))
    }

    /** The batch read from the recorded answer. */
    private suspend fun batch(): CandidateBatch =
        assertIs<Outcome.Success<CandidateBatch>>(discovery().second.connectedCandidates(500)).value

    @Test
    fun `reads the candidate batch`() =
        runTest {
            val batch = batch()

            assertEquals(1, batch.schema)
            val names =
                listOf(
                    "affinity",
                    "social_proof",
                    "velocity",
                    "tag_affinity",
                    "text_similarity",
                    "image_similarity",
                    "followed",
                    "two_hop",
                    "new_author",
                    "age",
                )
            assertEquals(names, batch.featureNames)
            val first = batch.candidates.first()
            assertEquals("111000000000000030", first.postId)
            assertEquals(listOf(0.1, 0.0, 0.4, 0.0, 0.3, 0.0, 1.0, 0.0, 0.0, 0.2), first.features)
            assertEquals(0.83, first.serverScore)
            assertEquals(false, first.isExploration)
            assertEquals(listOf(ConnectedReason.Followed), first.reasons)
            val second = batch.candidates[1]
            assertEquals(true, second.isExploration)
            assertEquals(listOf(ConnectedReason.Tag("lain")), second.reasons)
        }

    @Test
    fun `a candidate with the wrong number of features is dropped`() =
        runTest {
            assertEquals(
                listOf("111000000000000030", "111000000000000029"),
                batch().candidates.map { it.postId },
            )
        }

    @Test
    fun `asks for the limit, kept between one and a thousand`() =
        runTest {
            val (server, api) = discovery()

            assertIs<Outcome.Success<CandidateBatch>>(api.connectedCandidates(200))
            assertIs<Outcome.Success<CandidateBatch>>(api.connectedCandidates(5_000))
            assertIs<Outcome.Success<CandidateBatch>>(api.connectedCandidates(0))

            assertEquals(listOf("200", "1000", "1"), server.requests.map { it.url.parameters["limit"] })
            assertEquals(List(3) { HttpMethod.Get }, server.requests.map { it.method })
            assertEquals(List(3) { CANDIDATES }, server.requests.map { it.url.encodedPath })
        }

    @Test
    fun `a refused batch is a failure`() =
        runTest {
            val message = "candidates are only served to readers who rank on their device"
            val refusal = MockAnswer(body = """{"error":"$message"}""", status = HttpStatusCode.Forbidden)

            assertIs<Outcome.Failure>(discovery(refusal).second.connectedCandidates(500))
        }

    @Test
    fun `servers without the Connected timeline have no candidates`() =
        runTest {
            val server = MockApi(emptyMap())
            val api = ActivityPubDiscovery(server.client, Capabilities.NONE)
            val noConnected = Outcome.Failure(SessionError.Unsupported(capability = Capability.ConnectedTimeline))

            assertEquals(noConnected, api.connectedCandidates(500))
            assertTrue(server.requests.isEmpty())
        }

    private companion object {
        /** The path of the candidates endpoint. */
        const val CANDIDATES = "/api/v1/wired/timelines/connected/candidates"
    }
}
