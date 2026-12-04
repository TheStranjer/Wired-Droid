package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SearchType
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.ActivityPub
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.SearchResultsEntity
import zone.thewired.droid.protocol.activitypub.mapping.toSearchResults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ActivityPubSearchTest {
    private val account = AccountKey(ActivityPub.ID, ServerAddress("example.social"), "1")
    private val requests = mutableListOf<HttpRequestData>()
    private val fixture = Fixtures.read("api/search.json")
    private val expected =
        ApiJson.decodeFromString<SearchResultsEntity>(fixture).toSearchResults("example.social")

    /**
     * Search over a server whose answers come from [answers], by path; any other path is a 404, and a path
     * answering OK sends [body].
     */
    private fun search(
        answers: Map<String, HttpStatusCode>,
        body: String = fixture,
    ): ActivityPubSearch {
        val engine =
            MockEngine { request ->
                requests += request
                val status = answers[request.url.encodedPath] ?: HttpStatusCode.NotFound
                respond(content = if (status == HttpStatusCode.OK) body else "", status = status)
            }
        val api =
            ApiClient(
                http = HttpClient(engine),
                server = account.server,
                token = "token",
                log =
                    LogSink {
                        _,
                        _,
                        _,
                        ->
                    },
            )
        return ActivityPubSearch(api, account)
    }

    @Test
    fun `searches v2 with the query resolve and limit`() =
        runTest {
            val outcome = search(mapOf("/api/v2/search" to HttpStatusCode.OK)).search("kotlin lang")
            assertEquals(Outcome.Success(expected), outcome)
            assertTrue(expected.accounts.isNotEmpty() && expected.posts.isNotEmpty() && expected.hashtags.isNotEmpty())
            val url = requests.single().url.toString()
            assertEquals("https://example.social/api/v2/search?q=kotlin+lang&resolve=true&limit=20", url)
        }

    @Test
    fun `a blank query answers empty without a request`() =
        runTest {
            val outcome = search(emptyMap()).search("   ")
            assertEquals(Outcome.Success(SearchResults(emptyList(), emptyList(), emptyList())), outcome)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `falls back to v1 once when v2 is not found`() =
        runTest {
            val outcome = search(mapOf("/api/v1/search" to HttpStatusCode.OK)).search("kotlin")
            assertEquals(Outcome.Success(expected), outcome)
            assertEquals(
                listOf(
                    "https://example.social/api/v2/search?q=kotlin&resolve=true&limit=20",
                    "https://example.social/api/v1/search?q=kotlin&resolve=true&limit=20",
                ),
                requests.map { it.url.toString() },
            )
        }

    @Test
    fun `answers not found when v1 is missing too`() =
        runTest {
            assertEquals(Outcome.Failure(SessionError.NotFound), search(emptyMap()).search("kotlin"))
            assertEquals(2, requests.size)
        }

    @Test
    fun `passes a server error through without retrying`() =
        runTest {
            val outcome = search(mapOf("/api/v2/search" to HttpStatusCode.InternalServerError)).search("kotlin")
            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), outcome)
            assertEquals(1, requests.size)
        }

    /** The query parameters [request] was sent with. */
    private fun parametersOf(request: HttpRequestData): Map<String, String> =
        request.url.parameters
            .entries()
            .associate { it.key to it.value.single() }

    @Test
    fun `a typed first page asks with resolve`() =
        runTest {
            val outcome =
                search(mapOf("/api/v2/search" to HttpStatusCode.OK)).searchPage("kotlin", SearchType.Posts, 0)
            assertEquals(Outcome.Success(expected), outcome)
            assertEquals("example.social", requests.single().url.host)
            assertEquals("/api/v2/search", requests.single().url.encodedPath)
            assertEquals(
                mapOf("q" to "kotlin", "type" to "statuses", "limit" to "20", "offset" to "0", "resolve" to "true"),
                parametersOf(requests.single()),
            )
        }

    @Test
    fun `a later page asks without resolve`() =
        runTest {
            val outcome =
                search(mapOf("/api/v2/search" to HttpStatusCode.OK)).searchPage("kotlin", SearchType.Accounts, 20)
            assertEquals(Outcome.Success(expected), outcome)
            assertEquals(
                mapOf("q" to "kotlin", "type" to "accounts", "limit" to "20", "offset" to "20"),
                parametersOf(requests.single()),
            )
        }

    @Test
    fun `hashtags are asked by their wire name`() =
        runTest {
            val outcome =
                search(mapOf("/api/v2/search" to HttpStatusCode.OK)).searchPage("kotlin", SearchType.Hashtags, 0)
            assertEquals(Outcome.Success(expected), outcome)
            assertEquals("hashtags", requests.single().url.parameters["type"])
        }

    @Test
    fun `a typed page falls back to v1`() =
        runTest {
            val outcome =
                search(mapOf("/api/v1/search" to HttpStatusCode.OK)).searchPage("kotlin", SearchType.Posts, 20)
            assertEquals(Outcome.Success(expected), outcome)
            assertEquals(listOf("/api/v2/search", "/api/v1/search"), requests.map { it.url.encodedPath })
            assertEquals(parametersOf(requests.first()), parametersOf(requests.last()))
        }

    @Test
    fun `a blank typed query answers empty without a request`() =
        runTest {
            val outcome = search(emptyMap()).searchPage("   ", SearchType.Posts, 0)
            assertEquals(Outcome.Success(SearchResults(emptyList(), emptyList(), emptyList())), outcome)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `a typed page passes a failure through`() =
        runTest {
            val outcome =
                search(mapOf("/api/v2/search" to HttpStatusCode.InternalServerError))
                    .searchPage("kotlin", SearchType.Posts, 0)
            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), outcome)
            assertEquals(1, requests.size)
        }

    @Test
    fun `resolves an address to the first account`() =
        runTest {
            val outcome =
                search(mapOf("/api/v2/search" to HttpStatusCode.OK)).resolveAccount("https://far.example/@ada")
            assertEquals(Outcome.Success(expected.accounts.first()), outcome)
            val url = requests.single().url.toString()
            assertEquals(
                "https://example.social/api/v2/search" +
                    "?q=https%3A%2F%2Ffar.example%2F%40ada&resolve=true&type=accounts&limit=1",
                url,
            )
        }

    @Test
    fun `resolving falls back to v1 when v2 is not found`() =
        runTest {
            val outcome =
                search(mapOf("/api/v1/search" to HttpStatusCode.OK)).resolveAccount("https://far.example/@ada")
            assertEquals(Outcome.Success(expected.accounts.first()), outcome)
            assertEquals(listOf("/api/v2/search", "/api/v1/search"), requests.map { it.url.encodedPath })
        }

    @Test
    fun `resolving answers not found when no account matches`() =
        runTest {
            val empty =
                search(
                    answers = mapOf("/api/v2/search" to HttpStatusCode.OK),
                    body = """{"accounts":[],"statuses":[],"hashtags":[]}""",
                )
            val outcome = empty.resolveAccount("https://far.example/@nobody")
            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
        }

    @Test
    fun `resolving passes a server failure through`() =
        runTest {
            val outcome =
                search(mapOf("/api/v2/search" to HttpStatusCode.InternalServerError))
                    .resolveAccount("https://far.example/@ada")
            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), outcome)
            assertEquals(1, requests.size)
        }
}
