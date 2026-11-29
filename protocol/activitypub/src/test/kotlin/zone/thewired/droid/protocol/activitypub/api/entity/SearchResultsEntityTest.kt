package zone.thewired.droid.protocol.activitypub.api.entity

import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchResultsEntityTest {
    @Test
    fun `reads one account, one status and two hashtags`() {
        val results = ApiJson.decodeFromString<SearchResultsEntity>(Fixtures.read("api/search.json"))
        val account = results.accounts.single()
        assertEquals("ada", account.username)
        assertEquals(1204, account.followersCount)
        val status = results.statuses.single()
        assertEquals("111222333444555666", status.id)
        assertEquals("kotlin", status.tags.single().name)
        assertEquals(
            listOf(
                TagEntity(name = "kotlin", url = "https://wired.example/tags/kotlin"),
                TagEntity(name = "kotlinlang", url = "https://wired.example/tags/kotlinlang"),
            ),
            results.hashtags,
        )
    }

    @Test
    fun `decodes an empty object as empty results`() {
        val results = ApiJson.decodeFromString<SearchResultsEntity>("{}")
        assertEquals(emptyList(), results.accounts)
        assertEquals(emptyList(), results.statuses)
        assertEquals(emptyList(), results.hashtags)
    }
}
