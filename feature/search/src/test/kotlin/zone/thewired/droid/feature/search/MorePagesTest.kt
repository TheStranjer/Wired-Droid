package zone.thewired.droid.feature.search

import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SEARCH_PAGE_SIZE
import zone.thewired.droid.core.protocol.session.SearchResults
import zone.thewired.droid.core.protocol.session.SearchType
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MorePagesTest {
    private val loading = MorePages(query = "cats", loading = SearchType.Posts)

    /** Results with [size] items of each kind. */
    private fun page(size: Int): SearchResults =
        SearchResults(
            accounts = List(size) { SearchFixtures.account(id = "a$it") },
            posts = List(size) { SearchFixtures.post(id = "p$it") },
            hashtags = List(size) { "h$it" },
        )

    /** These pages after a page of [type] holding [size] items of each kind arrived. */
    private fun MorePages.arrived(
        type: SearchType,
        size: Int,
    ): MorePages = appended(type, Outcome.Success(page(size)))

    @Test
    fun `appends the accounts of an accounts page`() {
        val more = loading.arrived(SearchType.Accounts, 2)
        assertEquals(page(2).accounts, more.accounts)
        assertEquals(emptyList(), more.posts)
        assertEquals(emptyList(), more.hashtags)
        assertNull(more.loading)
    }

    @Test
    fun `appends the posts of a posts page`() {
        val more = loading.arrived(SearchType.Posts, 2)
        assertEquals(page(2).posts, more.posts)
        assertEquals(emptyList(), more.accounts)
        assertNull(more.loading)
    }

    @Test
    fun `appends the hashtags of a hashtags page once each`() {
        val more = loading.arrived(SearchType.Hashtags, 2).arrived(SearchType.Hashtags, 3)
        assertEquals(listOf("h0", "h1", "h2"), more.hashtags)
        assertEquals(emptyList(), more.posts)
    }

    @Test
    fun `only a short page exhausts its kind`() {
        assertEquals(emptySet(), loading.arrived(SearchType.Posts, SEARCH_PAGE_SIZE).exhausted)
        assertEquals(setOf(SearchType.Posts), loading.arrived(SearchType.Posts, SEARCH_PAGE_SIZE - 1).exhausted)
    }

    @Test
    fun `a failure keeps the items and says why`() {
        val before = loading.arrived(SearchType.Posts, 2).copy(loading = SearchType.Posts)
        val after = before.appended(SearchType.Posts, Outcome.Failure(SessionError.NotFound))
        assertEquals(before.copy(loading = null, error = SessionError.NotFound), after)
    }

    @Test
    fun `offers more of the kinds whose first answer was full`() {
        val first = page(SEARCH_PAGE_SIZE).copy(hashtags = listOf("wired"))
        val more =
            MorePages(
                hashtags = page(SEARCH_PAGE_SIZE).hashtags,
                exhausted = setOf(SearchType.Accounts),
                loading = SearchType.Posts,
                error = SessionError.NotFound,
            )
        val shown = SearchUiState.Results(first).withMore(more)
        assertEquals(setOf(SearchType.Posts), shown.moreTypes)
        assertEquals(SEARCH_PAGE_SIZE + 1, shown.results.hashtags.size)
        assertEquals(SearchType.Posts, shown.loadingType)
        assertEquals(SessionError.NotFound, shown.moreError)
    }

    @Test
    fun `counts each kind`() {
        val results = SearchFixtures.results()
        assertEquals(listOf(1, 1, 2), SearchType.entries.map { results.count(it) })
    }

    @Test
    fun `each tab but all shows one kind`() {
        assertEquals(
            listOf(null, SearchType.Accounts, SearchType.Hashtags, SearchType.Posts),
            SearchTab.entries.map { it.type() },
        )
    }
}
