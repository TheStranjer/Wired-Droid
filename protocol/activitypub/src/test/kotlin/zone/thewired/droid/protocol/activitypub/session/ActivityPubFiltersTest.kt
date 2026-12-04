package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.FilterKeyword
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class ActivityPubFiltersTest {
    private val withFilters = Capabilities(setOf(Capability.FilterGroups))

    private val spoilers =
        ContentFilter(
            id = "12",
            title = "spoilers",
            contexts = setOf(FilterContext.Home, FilterContext.Public),
            action = FilterAction.Warn,
            keywords = listOf(FilterKeyword("31", "finale", true), FilterKeyword("32", "season 3", false)),
            expiresAt = null,
        )

    private val politics =
        ContentFilter(
            id = "13",
            title = "politics",
            contexts = setOf(FilterContext.Notifications, FilterContext.Thread),
            action = FilterAction.Hide,
            keywords = listOf(FilterKeyword("33", "vote", true)),
            expiresAt = Instant.parse("2027-01-01T00:00:00Z"),
        )

    private val draft =
        FilterDraft(
            title = "spoilers",
            contexts = setOf(FilterContext.Public, FilterContext.Home),
            action = FilterAction.Warn,
            keywords = listOf(FilterKeyword(null, "finale", true)),
        )

    private fun fixture(name: String): String = Fixtures.read("api/$name.json")

    private fun filters(
        answers: Map<String, MockAnswer>,
        capabilities: Capabilities = withFilters,
    ): Pair<MockApi, ActivityPubFilters> {
        val server = MockApi(answers)
        return server to ActivityPubFilters(server.client, capabilities)
    }

    private fun body(request: HttpRequestData): JsonObject =
        assertIs<JsonObject>(ApiJson.parseToJsonElement(assertIs<TextContent>(request.body).text))

    private suspend fun listed(name: String): List<ContentFilter> {
        val (_, api) = filters(mapOf(PATH to MockAnswer(fixture(name))))
        return assertIs<Outcome.Success<List<ContentFilter>>>(api.filters()).value
    }

    @Test
    fun `lists the filters with their keywords`() =
        runTest {
            val (server, api) = filters(mapOf(PATH to MockAnswer(fixture("filters-v2-mastodon"))))
            assertEquals(Outcome.Success(listOf(spoilers, politics)), api.filters())
            assertEquals(HttpMethod.Get, server.requests.single().method)
            assertEquals(PATH, server.path())
        }

    @Test
    fun `every server family lists filters in the same shape`() =
        runTest {
            val mastodon = listed("filters-v2-mastodon")
            val wired = listed("filters-v2-wired")
            assertEquals("0190a0a0-0000-7000-8000-000000000012", wired.first().id)
            val renumbered =
                wired.zip(mastodon) { filter, other ->
                    val keywords = filter.keywords.zip(other.keywords) { keyword, same -> keyword.copy(id = same.id) }
                    filter.copy(id = other.id, keywords = keywords)
                }
            assertEquals(mastodon, renumbered)
            assertEquals(FilterAction.Warn, wired.first().action)
        }

    @Test
    fun `creates a filter from a draft`() =
        runTest {
            val (server, api) = filters(mapOf(PATH to MockAnswer(fixture("filter-v2"))))
            assertEquals(Outcome.Success(spoilers), api.create(draft))
            val request = server.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(PATH, server.path())
            val expected =
                """{"title":"spoilers","context":["home","public"],"filter_action":"warn",""" +
                    """"keywords_attributes":[{"keyword":"finale","whole_word":true}]}"""
            assertEquals(expected, assertIs<TextContent>(request.body).text)
        }

    @Test
    fun `sends the expiry when there is one`() =
        runTest {
            val (server, api) = filters(mapOf(PATH to MockAnswer(fixture("filter-v2"))))
            assertEquals(Outcome.Success(spoilers), api.create(draft.copy(expiresInSeconds = 3600)))
            assertEquals(JsonPrimitive(3600), body(server.requests.single())["expires_in"])
        }

    @Test
    fun `updates a filter, removing and adding keywords`() =
        runTest {
            val (server, api) = filters(mapOf("$PATH/12" to MockAnswer(fixture("filter-v2"))))
            val changed =
                draft.copy(
                    keywords = listOf(FilterKeyword("31", "finale", true), FilterKeyword(null, "spoiler", false)),
                    removedKeywordIds = listOf("32"),
                )
            assertEquals(Outcome.Success(spoilers), api.update("12", changed))
            val request = server.requests.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("$PATH/12", server.path())
            val attributes =
                """[{"id":"31","keyword":"finale","whole_word":true},""" +
                    """{"keyword":"spoiler","whole_word":false},{"id":"32","_destroy":true}]"""
            assertEquals(ApiJson.parseToJsonElement(attributes), body(request)["keywords_attributes"])
            assertEquals(JsonNull, body(request)["expires_in"])
        }

    @Test
    fun `deletes a filter`() =
        runTest {
            val (server, api) = filters(mapOf("$PATH/12" to MockAnswer("{}")))
            assertEquals(Outcome.Success(Unit), api.delete("12"))
            assertEquals(HttpMethod.Delete, server.requests.single().method)
            assertEquals("$PATH/12", server.path())
        }

    @Test
    fun `passes failures through`() =
        runTest {
            val (_, api) = filters(mapOf(PATH to MockAnswer(body = "", status = HttpStatusCode.NotFound)))
            assertEquals(Outcome.Failure(SessionError.NotFound), api.filters())
        }

    @Test
    fun `uses the v1 api without filter groups`() =
        runTest {
            val (server, api) = filters(emptyMap(), Capabilities.NONE)
            assertIs<Outcome.Failure>(api.filters())
            assertIs<Outcome.Failure>(api.create(draft))
            assertIs<Outcome.Failure>(api.update("12", draft))
            assertIs<Outcome.Failure>(api.delete("12"))
            val paths = server.requests.map { it.url.encodedPath }
            assertEquals("/api/v1/filters", paths[0])
            assertEquals("/api/v1/filters", paths[1])
            assertEquals("/api/v1/filters/12", paths[2])
            assertEquals("/api/v1/filters/12", paths[3])
        }

    private companion object {
        const val PATH = "/api/v2/filters"
    }
}
