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
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
    fun `setPinned true posts to pin`() =
        runTest {
            val outcome = interactions(body = fixture("status-pinned")).setPinned("42", pin = true)
            val expected = expectedPost("status-pinned")
            assertTrue(expected.isPinned)
            assertEquals(Outcome.Success(expected), outcome)
            assertRequest(HttpMethod.Post, "/api/v1/statuses/42/pin")
        }

    @Test
    fun `setPinned false posts to unpin`() =
        runTest {
            assertEquals(Outcome.Success(expectedPost()), interactions().setPinned("42", pin = false))
            assertRequest(HttpMethod.Post, "/api/v1/statuses/42/unpin")
        }

    @Test
    fun `setPinned passes a failure through`() =
        runTest {
            val interactions = interactions(status = HttpStatusCode.NotFound, body = "")
            assertEquals(Outcome.Failure(SessionError.NotFound), interactions.setPinned("42", pin = true))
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

    private fun server(
        path: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        link: String? = null,
    ): MockServer.MockApi =
        MockServer.MockApi(mapOf(path to MockServer.MockAnswer(body = body, status = status, link = link)))

    private fun MockServer.MockApi.interactions(vararg features: Capability): ActivityPubInteractions =
        ActivityPubInteractions(api = client, account = account, capabilities = Capabilities(features.toSet()))

    private fun expectedAccounts(): List<Author> =
        ApiJson
            .decodeFromString<List<AccountEntity>>(fixture("favourited-by"))
            .map { it.toAuthor(localHost = "example.social") }

    private fun handles(authors: List<Author>): List<String> = authors.map { "${it.handle.user}@${it.handle.host}" }

    @Test
    fun `favourited by reads a page of twenty accounts`() =
        runTest {
            val server = server("/api/v1/statuses/42/favourited_by", fixture("favourited-by"))
            val outcome = server.interactions().favouritedBy("42", null)
            assertEquals(Outcome.Success(Page(expectedAccounts(), next = null, previous = null)), outcome)
            assertEquals(listOf("ada@example.social", "bob@social.example"), handles(expectedAccounts()))
            assertEquals(HttpMethod.Get, server.requests.single().method)
            assertEquals("20", server.parameters()["limit"])
        }

    @Test
    fun `boosted by reads a page of twenty accounts`() =
        runTest {
            val server = server("/api/v1/statuses/42/reblogged_by", fixture("favourited-by"))
            val outcome = server.interactions().boostedBy("42", null)
            assertEquals(Outcome.Success(Page(expectedAccounts(), next = null, previous = null)), outcome)
            assertEquals("/api/v1/statuses/42/reblogged_by", server.path())
            assertEquals("20", server.parameters()["limit"])
        }

    @Test
    fun `account lists return the link cursor and send it back`() =
        runTest {
            val link = """<https://example.social/api/v1/statuses/42/x?max_id=5>; rel="next""""
            val paths = listOf("/api/v1/statuses/42/favourited_by", "/api/v1/statuses/42/reblogged_by")
            val server =
                MockServer.MockApi(paths.associateWith { MockServer.MockAnswer(body = "[]", link = link) })
            val interactions = server.interactions()
            val expected = Outcome.Success(Page<Author>(emptyList(), next = Cursor("max_id=5"), previous = null))

            assertEquals(expected, interactions.favouritedBy("42", Cursor("max_id=100")))
            assertEquals(expected, interactions.boostedBy("42", Cursor("max_id=100")))
            assertEquals(listOf("100", "100"), server.requests.map { it.url.parameters["max_id"] })
        }

    @Test
    fun `account lists of a missing status are not found`() =
        runTest {
            val server =
                MockServer.MockApi(
                    listOf("favourited_by", "reblogged_by").associate { list ->
                        "/api/v1/statuses/42/$list" to
                            MockServer.MockAnswer(body = "", status = HttpStatusCode.NotFound)
                    },
                )
            val notFound = Outcome.Failure(SessionError.NotFound)
            assertEquals(notFound, server.interactions().favouritedBy("42", null))
            assertEquals(notFound, server.interactions().boostedBy("42", null))
        }

    @Test
    fun `quoted by reads the standard path and lists each author once`() =
        runTest {
            val server = server("/api/v1/statuses/42/quotes", fixture("timeline-home"))
            val outcome = server.interactions(Capability.QuotePosting).quotedBy("42", null)
            val page = (outcome as Outcome.Success).value
            assertEquals(listOf("ada@example.social", "bob@social.example"), handles(page.items))
            assertEquals("/api/v1/statuses/42/quotes", server.path())
            assertEquals("20", server.parameters()["limit"])
        }

    @Test
    fun `quoted by falls back to the extension path when the standard one is missing`() =
        runTest {
            val link = """<https://example.social/x?max_id=5>; rel="next""""
            val paths = listOf("/api/v1/statuses/42/quotes", "/api/v1/pleroma/statuses/42/quotes")
            val server =
                MockServer.MockApi(
                    mapOf(
                        paths[0] to MockServer.MockAnswer(body = "", status = HttpStatusCode.NotFound),
                        paths[1] to MockServer.MockAnswer(body = fixture("timeline-home"), link = link),
                    ),
                )
            val interactions = server.interactions(Capability.QuotePosting)
            val outcome = interactions.quotedBy("42", Cursor("max_id=100"))
            val page = (outcome as Outcome.Success).value
            assertEquals(listOf("ada@example.social", "bob@social.example"), handles(page.items))
            assertEquals(Cursor("max_id=5"), page.next)
            assertEquals(paths, server.requests.map { it.url.encodedPath })
            assertEquals(listOf("100", "100"), server.requests.map { it.url.parameters["max_id"] })
        }

    @Test
    fun `quoted by does not fall back on other failures`() =
        runTest {
            val server = server("/api/v1/statuses/42/quotes", "", status = HttpStatusCode.InternalServerError)
            val outcome = server.interactions(Capability.QuotePosting).quotedBy("42", null)
            val error = assertIs<SessionError.Server>(assertIs<Outcome.Failure>(outcome).error)
            assertEquals(500, error.status)
            assertEquals("/api/v1/statuses/42/quotes", server.path())
        }

    @Test
    fun `quoted by reports a missing post when neither path has it`() =
        runTest {
            val paths = listOf("/api/v1/statuses/42/quotes", "/api/v1/pleroma/statuses/42/quotes")
            val missing = MockServer.MockAnswer(body = "", status = HttpStatusCode.NotFound)
            val server = MockServer.MockApi(paths.associateWith { missing })
            val outcome = server.interactions(Capability.QuotePosting).quotedBy("42", null)
            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
            assertEquals(paths, server.requests.map { it.url.encodedPath })
        }

    @Test
    fun `quoted by does not depend on local-only posts`() =
        runTest {
            val server = server("/api/v1/statuses/42/quotes", fixture("timeline-home"))
            val interactions = server.interactions(Capability.QuotePosting, Capability.LocalOnlyPosts)
            assertIs<Outcome.Success<*>>(interactions.quotedBy("42", null))
            assertEquals("/api/v1/statuses/42/quotes", server.path())
        }

    @Test
    fun `quoted by is refused without quote posting and sends no request`() =
        runTest {
            val server = server("/api/v1/statuses/42/quotes", "[]")
            val outcome = server.interactions().quotedBy("42", null)
            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.QuotePosting)), outcome)
            assertTrue(server.requests.isEmpty())
        }

    @Test
    fun `reaction accounts groups the accounts by reaction`() =
        runTest {
            val server = server("/api/v1/pleroma/statuses/42/reactions", fixture("reactions-pleroma"))
            val outcome = server.interactions(Capability.EmojiReactions).reactionAccounts("42")
            val groups = (outcome as Outcome.Success).value
            assertEquals(
                listOf(
                    Reaction(emoji = "🔥", url = null, count = 2, isMine = true),
                    Reaction(
                        emoji = "blobcat",
                        url = "https://wired.example/emoji/blobcat.png",
                        count = 1,
                        isMine = false,
                    ),
                ),
                groups.map { it.reaction },
            )
            assertEquals(
                listOf(listOf("ada@example.social", "bob@social.example"), listOf("grace@social.example")),
                groups.map { handles(it.accounts) },
            )
            assertEquals(HttpMethod.Get, server.requests.single().method)
        }

    @Test
    fun `reaction accounts are refused without the capability and send no request`() =
        runTest {
            val server = server("/api/v1/pleroma/statuses/42/reactions", "[]")
            val outcome = server.interactions().reactionAccounts("42")
            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.EmojiReactions)), outcome)
            assertTrue(server.requests.isEmpty())
        }

    @Test
    fun `reactions embedded in a status still decode without accounts`() {
        val status = ApiJson.decodeFromString<StatusEntity>(fixture("status-reactions"))
        val reactions = status.pleroma?.emojiReactions.orEmpty()
        assertEquals(listOf("🔥", "blobcat"), reactions.map { it.name })
        assertTrue(reactions.all { it.accounts.isEmpty() })
    }
}
