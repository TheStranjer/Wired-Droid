package zone.thewired.droid.core.data.paging

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import androidx.paging.PagingState
import androidx.paging.testing.TestPager
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class OutcomePagingSourceTest {
    private val first = Cursor("first")
    private val second = Cursor("second")
    private val requested = mutableListOf<Cursor?>()

    private fun source(pages: Map<Cursor?, Page<String>>): OutcomePagingSource<String> =
        OutcomePagingSource { cursor ->
            requested += cursor
            pages[cursor]?.let { Outcome.Success(it) } ?: Outcome.Failure(SessionError.NotFound)
        }

    private fun refresh(key: Cursor?): LoadParams<Cursor> = LoadParams.Refresh(key, 10, false)

    @Test
    fun `loads the first page with its next key`() =
        runTest {
            val pager =
                TestPager(PagingConfig(pageSize = 2), source(mapOf(null to Page(listOf("a", "b"), first, null))))
            val result = assertIs<LoadResult.Page<Cursor, String>>(pager.refresh())
            assertEquals(listOf("a", "b"), result.data)
            assertEquals(first, result.nextKey)
            assertNull(result.prevKey)
        }

    @Test
    fun `append loads the page at the next cursor`() =
        runTest {
            val pages =
                mapOf(
                    null to Page(listOf("a"), first, null),
                    first to Page(listOf("b"), null, null),
                )
            val pager = TestPager(PagingConfig(pageSize = 1), source(pages))
            pager.refresh()
            val result = assertIs<LoadResult.Page<Cursor, String>>(pager.append())
            assertEquals(listOf("b"), result.data)
            assertNull(result.nextKey)
            assertEquals(listOf(null, first), requested)
        }

    @Test
    fun `a failure becomes an error carrying the session error`() =
        runTest {
            val result = source(emptyMap()).load(refresh(null))
            val error = assertIs<LoadResult.Error<Cursor, String>>(result)
            val exception = assertIs<SessionErrorException>(error.throwable)
            assertEquals(SessionError.NotFound, exception.error)
        }

    @Test
    fun `the refresh key is always null`() {
        val state =
            PagingState<Cursor, String>(
                pages = emptyList(),
                anchorPosition = 0,
                config = PagingConfig(pageSize = 1),
                leadingPlaceholderCount = 0,
            )
        assertNull(source(emptyMap()).getRefreshKey(state))
    }

    @Test
    fun `an empty page pointing at its own cursor ends the list`() =
        runTest {
            val result = source(mapOf(first to Page(emptyList(), first, null))).load(refresh(first))
            assertNull(assertIs<LoadResult.Page<Cursor, String>>(result).nextKey)
        }

    @Test
    fun `an empty page pointing elsewhere keeps its next key`() =
        runTest {
            val result = source(mapOf(first to Page(emptyList(), second, null))).load(refresh(first))
            assertEquals(second, assertIs<LoadResult.Page<Cursor, String>>(result).nextKey)
        }

    @Test
    fun `a load from a cursor passes previous as the previous key`() =
        runTest {
            val result = source(mapOf(first to Page(listOf("a"), second, Cursor("newer")))).load(refresh(first))
            assertEquals(Cursor("newer"), assertIs<LoadResult.Page<Cursor, String>>(result).prevKey)
        }

    @Test
    fun `a load from the top never pages towards newer items`() =
        runTest {
            val result = source(mapOf(null to Page(listOf("a"), null, Cursor("newer")))).load(refresh(null))
            assertNull(assertIs<LoadResult.Page<Cursor, String>>(result).prevKey)
        }
}
