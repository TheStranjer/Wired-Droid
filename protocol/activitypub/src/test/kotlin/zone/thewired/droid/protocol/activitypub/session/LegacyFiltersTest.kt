package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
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
import kotlin.test.assertTrue
import kotlin.time.Instant

class LegacyFiltersTest {
    private val finale =
        ContentFilter(
            id = "5",
            title = "finale",
            contexts = setOf(FilterContext.Home, FilterContext.Public),
            action = FilterAction.Hide,
            keywords = listOf(FilterKeyword("5", "finale", true)),
            expiresAt = null,
        )

    private val season =
        ContentFilter(
            id = "6",
            title = "season 3",
            contexts = setOf(FilterContext.Notifications),
            action = FilterAction.Warn,
            keywords = listOf(FilterKeyword("6", "season 3", false)),
            expiresAt = Instant.parse("2027-01-01T00:00:00Z"),
        )

    private val draft =
        FilterDraft(
            title = "ignored title",
            contexts = setOf(FilterContext.Home, FilterContext.Account),
            action = FilterAction.Hide,
            keywords = listOf(FilterKeyword(null, "finale", true)),
        )

    private fun fixture(name: String): String = Fixtures.read("api/$name.json")

    private fun filters(answers: Map<String, MockAnswer>): Pair<MockApi, LegacyFilters> {
        val server = MockApi(answers)
        return server to LegacyFilters(server.client)
    }

    private fun body(request: HttpRequestData): JsonObject =
        assertIs<JsonObject>(ApiJson.parseToJsonElement(assertIs<TextContent>(request.body).text))

    private suspend fun listed(name: String): List<ContentFilter> {
        val (_, api) = filters(mapOf(PATH to MockAnswer(fixture(name))))
        return assertIs<Outcome.Success<List<ContentFilter>>>(api.filters()).value
    }

    private suspend fun assertRefused(refused: FilterDraft) {
        val (server, api) = filters(emptyMap())
        val unsupported = Outcome.Failure(SessionError.Unsupported(capability = Capability.FilterGroups))
        assertEquals(unsupported, api.create(refused))
        assertEquals(unsupported, api.update("5", refused))
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun `lists v1 filters as one-keyword filters`() =
        runTest {
            val (server, api) = filters(mapOf(PATH to MockAnswer(fixture("filters-v1-pleroma"))))
            assertEquals(Outcome.Success(listOf(finale, season)), api.filters())
            assertEquals(HttpMethod.Get, server.requests.single().method)
            assertEquals(PATH, server.path())
        }

    @Test
    fun `pleroma and akkoma map to the same filters`() =
        runTest {
            assertEquals(listed("filters-v1-pleroma"), listed("filters-v1-akkoma"))
        }

    @Test
    fun `creates a v1 filter from a one-keyword draft`() =
        runTest {
            val (server, api) = filters(mapOf(PATH to MockAnswer(fixture("filter-v1-pleroma"))))
            assertEquals(Outcome.Success(finale), api.create(draft))
            val request = server.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(PATH, server.path())
            val expected = """{"phrase":"finale","context":["home"],"irreversible":true,"whole_word":true}"""
            assertEquals(expected, assertIs<TextContent>(request.body).text)
        }

    @Test
    fun `updates a v1 filter`() =
        runTest {
            val (server, api) = filters(mapOf("$PATH/5" to MockAnswer(fixture("filter-v1-pleroma"))))
            assertEquals(Outcome.Success(finale), api.update("5", draft))
            val request = server.requests.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("$PATH/5", server.path())
            assertEquals(JsonPrimitive("finale"), body(request)["phrase"])
            assertEquals(JsonNull, body(request)["expires_in"])
        }

    @Test
    fun `updates a v1 filter with an expiry`() =
        runTest {
            val (server, api) = filters(mapOf("$PATH/5" to MockAnswer(fixture("filter-v1-pleroma"))))
            assertEquals(Outcome.Success(finale), api.update("5", draft.copy(expiresInSeconds = 600)))
            assertEquals(JsonPrimitive(600), body(server.requests.single())["expires_in"])
        }

    @Test
    fun `deletes a v1 filter`() =
        runTest {
            val (server, api) = filters(mapOf("$PATH/5" to MockAnswer("{}")))
            assertEquals(Outcome.Success(Unit), api.delete("5"))
            assertEquals(HttpMethod.Delete, server.requests.single().method)
            assertEquals("$PATH/5", server.path())
        }

    @Test
    fun `refuses a draft with several keywords`() =
        runTest {
            val keywords = listOf(FilterKeyword(null, "finale", true), FilterKeyword(null, "spoiler", true))
            assertRefused(draft.copy(keywords = keywords))
        }

    @Test
    fun `refuses a draft for the account context only`() =
        runTest {
            assertRefused(draft.copy(contexts = setOf(FilterContext.Account)))
        }

    private companion object {
        const val PATH = "/api/v1/filters"
    }
}
