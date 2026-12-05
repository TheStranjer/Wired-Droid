package zone.thewired.droid.feature.timeline

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the search for the saved place asks for as the list loads. */
class PlaceSearchTest {
    /** A list holding [keys] that is idle, starts at its newest post and has older ones to load. */
    private fun loaded(vararg keys: String): LoadedPosts =
        LoadedPosts(
            keys = keys.toList(),
            isRefreshing = false,
            hasFailed = false,
            isNewestLoaded = true,
            isOldestLoaded = false,
            isSavedCopy = false,
        )

    @Test
    fun `finds a loaded post even while loading or after a failure`() {
        val search = PlaceSearch("80")
        assertEquals(SearchStep.Found(1), search.next(loaded("90", "80").copy(isRefreshing = true)))
        assertEquals(SearchStep.Found(0), search.next(loaded("80").copy(hasFailed = true)))
    }

    @Test
    fun `waits while the list refreshes or holds nothing`() {
        val search = PlaceSearch("10")
        assertEquals(SearchStep.Wait, search.next(loaded("90").copy(isRefreshing = true)))
        assertEquals(SearchStep.Wait, search.next(loaded()))
    }

    @Test
    fun `gives up quietly on a failed load`() {
        val step = PlaceSearch("10").next(loaded("90").copy(hasFailed = true))
        assertEquals(SearchStep.GiveUp(isTooFarBack = false), step)
    }

    @Test
    fun `loads the newer posts first`() {
        val step = PlaceSearch("95").next(loaded("90").copy(isNewestLoaded = false))
        assertEquals(SearchStep.LoadNewer, step)
    }

    @Test
    fun `brings a saved copy up to date once for a newer post`() {
        val search = PlaceSearch("95")
        val copy = loaded("90").copy(isSavedCopy = true)
        assertEquals(SearchStep.Refresh, search.next(copy))
        assertEquals(SearchStep.LoadOlder, search.next(copy))
    }

    @Test
    fun `does not refresh for an older post or a list that is no copy`() {
        assertEquals(SearchStep.LoadOlder, PlaceSearch("10").next(loaded("90").copy(isSavedCopy = true)))
        assertEquals(SearchStep.LoadOlder, PlaceSearch("95").next(loaded("90")))
    }

    @Test
    fun `gives up after five older pages`() {
        val search = PlaceSearch("10")
        listOf("90", "80", "70", "60", "50").forEach { oldest ->
            assertEquals(SearchStep.LoadOlder, search.next(loaded(oldest)))
        }
        assertEquals(SearchStep.GiveUp(isTooFarBack = true), search.next(loaded("40")))
    }

    @Test
    fun `counts only the pages that reach further back`() {
        val search = PlaceSearch("10")
        listOf("90", "80", "70", "60", "50", "50", "90", "60").forEach { oldest ->
            assertEquals(SearchStep.LoadOlder, search.next(loaded(oldest)))
        }
    }

    @Test
    fun `finds a post on the fifth older page`() {
        val search = PlaceSearch("40")
        listOf("90", "80", "70", "60", "50").forEach { oldest ->
            assertEquals(SearchStep.LoadOlder, search.next(loaded(oldest)))
        }
        assertEquals(SearchStep.Found(0), search.next(loaded("40")))
    }

    @Test
    fun `gives up when the list ends without the post`() {
        val step = PlaceSearch("10").next(loaded("90").copy(isOldestLoaded = true))
        assertEquals(SearchStep.GiveUp(isTooFarBack = true), step)
    }
}
