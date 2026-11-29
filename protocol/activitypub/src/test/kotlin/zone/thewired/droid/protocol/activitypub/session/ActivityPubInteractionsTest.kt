package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActivityPubInteractionsTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()

    private fun fixture(name: String): String = Fixtures.read("api/$name.json")

    private fun interactions(
        features: Set<Capability> = setOf(Capability.EmojiReactions),
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = fixture("status-plain"),
    ): ActivityPubInteractions {
        val engine =
            MockEngine { request ->
                requests += request
                respond(
                    content = body,
                    status = status,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        val api =
            ApiClient(
                http = HttpClient(engine),
                server = account.server,
                token = "token",
                log = LogSink { _, _, _ -> },
            )
        return ActivityPubInteractions(api = api, account = account, capabilities = Capabilities(features))
    }

    private fun expectedPost(name: String = "status-plain"): Post =
        ApiJson.decodeFromString<StatusEntity>(fixture(name)).toPost(localHost = "example.social")

    private fun assertRequest(
        method: HttpMethod,
        path: String,
    ) {
        val request = requests.single()
        assertEquals(method, request.method)
        assertEquals(path, request.url.encodedPath)
    }

    @Test
    fun `favouriting posts to favourite and answers the post`() =
        runTest {
            val outcome = interactions().setFavourite("42", favourite = true)
            assertEquals(Outcome.Success(expectedPost()), outcome)
            assertRequest(HttpMethod.Post, "/api/v1/statuses/42/favourite")
        }

    @Test
    fun `unfavouriting posts to unfavourite`() =
        runTest {
            assertEquals(Outcome.Success(expectedPost()), interactions().setFavourite("42", favourite = false))
            assertRequest(HttpMethod.Post, "/api/v1/statuses/42/unfavourite")
        }

    @Test
    fun `boosting unwraps the wrapper and clears the boost`() =
        runTest {
            val outcome = interactions(body = fixture("status-reblog")).setBoost("42", boost = true)
            val expected = expectedPost("status-reblog")
            assertNotNull(expected.boost)
            assertEquals(Outcome.Success(expected.copy(boost = null)), outcome)
            assertNull((outcome as Outcome.Success).value.boost)
            assertEquals("444555666777888999", outcome.value.id)
            assertRequest(HttpMethod.Post, "/api/v1/statuses/42/reblog")
        }

    @Test
    fun `unboosting posts to unreblog`() =
        runTest {
            val outcome = interactions().setBoost("42", boost = false)
            assertEquals(Outcome.Success(expectedPost()), outcome)
            assertRequest(HttpMethod.Post, "/api/v1/statuses/42/unreblog")
        }

    @Test
    fun `bookmarking posts to bookmark and unbookmark`() =
        runTest {
            val interactions = interactions()
            assertEquals(Outcome.Success(expectedPost()), interactions.setBookmark("42", bookmark = true))
            assertEquals(Outcome.Success(expectedPost()), interactions.setBookmark("42", bookmark = false))
            assertEquals(
                listOf("/api/v1/statuses/42/bookmark", "/api/v1/statuses/42/unbookmark"),
                requests.map { it.url.encodedPath },
            )
            assertTrue(requests.all { it.method == HttpMethod.Post })
        }

    @Test
    fun `reacting puts the url encoded emoji`() =
        runTest {
            val outcome = interactions().setReaction("42", "🔥", react = true)
            assertEquals(Outcome.Success(expectedPost()), outcome)
            assertRequest(HttpMethod.Put, "/api/v1/pleroma/statuses/42/reactions/%F0%9F%94%A5")
        }

    @Test
    fun `reacting with a custom emoji sends the shortcode without colons`() =
        runTest {
            assertEquals(Outcome.Success(expectedPost()), interactions().setReaction("42", ":blobcat:", react = true))
            assertRequest(HttpMethod.Put, "/api/v1/pleroma/statuses/42/reactions/blobcat")
        }

    @Test
    fun `removing a reaction deletes the same path`() =
        runTest {
            val outcome = interactions().setReaction("42", "🔥", react = false)
            assertEquals(Outcome.Success(expectedPost()), outcome)
            assertRequest(HttpMethod.Delete, "/api/v1/pleroma/statuses/42/reactions/%F0%9F%94%A5")
        }

    @Test
    fun `reactions are refused without the capability and send no request`() =
        runTest {
            val outcome = interactions(features = emptySet()).setReaction("42", "🔥", react = true)
            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.EmojiReactions)), outcome)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a missing status is passed through as not found`() =
        runTest {
            val interactions = interactions(status = HttpStatusCode.NotFound, body = "")
            val notFound = Outcome.Failure(SessionError.NotFound)
            assertEquals(notFound, interactions.setFavourite("42", favourite = true))
            assertEquals(notFound, interactions.setBoost("42", boost = true))
            assertEquals(notFound, interactions.setBookmark("42", bookmark = true))
            assertEquals(notFound, interactions.setReaction("42", "🔥", react = true))
        }
}
