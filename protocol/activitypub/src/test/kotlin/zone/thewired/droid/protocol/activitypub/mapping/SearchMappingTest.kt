package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.SearchResultsEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchMappingTest {
    @Test
    fun `maps the search fixture`() {
        val entity = ApiJson.decodeFromString<SearchResultsEntity>(Fixtures.read("api/search.json"))
        val post =
            samplePost(
                id = "111222333444555666",
                url = "https://wired.example/@ada/111222333444555666",
                author = sampleAda,
                createdAt = "2026-11-20T09:15:30Z",
                content = "<p>Compilers are just very strict poets. #kotlin</p>",
            ).copy(tags = listOf("kotlin"))
        val expected =
            SearchResults(accounts = listOf(sampleAda), posts = listOf(post), hashtags = listOf("kotlin", "kotlinlang"))
        assertEquals(expected, entity.toSearchResults(SAMPLE_HOST))
    }

    @Test
    fun `maps empty search results`() {
        val entity = ApiJson.decodeFromString<SearchResultsEntity>("{}")
        assertEquals(SearchResults(emptyList(), emptyList(), emptyList()), entity.toSearchResults(SAMPLE_HOST))
    }
}
