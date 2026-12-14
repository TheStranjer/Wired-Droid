package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Reading posts by id with [ActivityPubTimelines]. */
class ActivityPubTimelinesPostsTest {
    /** Timelines on a server that gives [answer] for the statuses. */
    private fun timelines(
        answer: MockAnswer = MockAnswer(body = Fixtures.read("api/statuses-by-id.json")),
    ): Pair<MockApi, ActivityPubTimelines> {
        val server = MockApi(mapOf(STATUSES to answer))
        return server to ActivityPubTimelines(server.client, server.account, Capabilities.NONE)
    }

    /** The ids of the posts in [outcome], which must be a success. */
    private fun ids(outcome: Outcome<List<Post>>): List<String> =
        assertIs<Outcome.Success<List<Post>>>(outcome).value.map { it.id }

    @Test
    fun `reads posts by id in the order asked`() =
        runTest {
            val (server, api) = timelines()
            val asked = listOf("111000000000000030", "111000000000000029")

            assertEquals(asked, ids(api.posts(asked)))
            assertEquals(HttpMethod.Get, server.requests.single().method)
            assertEquals(STATUSES, server.path())
            assertEquals(asked, server.parameters().getAll("id[]"))
        }

    @Test
    fun `asks for at most forty per request`() =
        runTest {
            val (server, api) = timelines(MockAnswer(body = "[]"))
            val asked = List(90) { "$it" }

            assertEquals(Outcome.Success(emptyList()), api.posts(asked))
            val sent =
                server.requests.map { request ->
                    request.url.parameters
                        .getAll("id[]")
                        .orEmpty()
                }
            assertEquals(listOf(40, 40, 10), sent.map { it.size })
            assertEquals(asked, sent.flatten())
        }

    @Test
    fun `posts the server no longer has are left out`() =
        runTest {
            val (_, api) = timelines()

            val outcome = api.posts(listOf("111000000000000030", "gone", "111000000000000029"))

            assertEquals(listOf("111000000000000030", "111000000000000029"), ids(outcome))
        }

    @Test
    fun `stops at the first failed request`() =
        runTest {
            val (server, api) = timelines(MockAnswer(body = "", status = HttpStatusCode.NotFound))

            assertEquals(Outcome.Failure(SessionError.NotFound), api.posts(List(90) { "$it" }))
            assertEquals(1, server.requests.size)
        }

    @Test
    fun `no ids make no request`() =
        runTest {
            val (server, api) = timelines()

            assertEquals(Outcome.Success(emptyList()), api.posts(emptyList()))
            assertTrue(server.requests.isEmpty())
        }

    private companion object {
        /** The path of the statuses endpoint. */
        const val STATUSES = "/api/v1/statuses"
    }
}
