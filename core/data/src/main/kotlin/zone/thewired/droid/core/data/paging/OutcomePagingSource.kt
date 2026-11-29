package zone.thewired.droid.core.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/**
 * Pages a list served as session [Page]s, calling [load] with the cursor of the page to fetch.
 *
 * A refresh starts from the newest items and never pages towards newer ones; pull to refresh
 * covers that. A failure travels as a [SessionErrorException].
 */
public class OutcomePagingSource<T : Any>(
    private val load: suspend (Cursor?) -> Outcome<Page<T>>,
) : PagingSource<Cursor, T>() {
    override suspend fun load(params: LoadParams<Cursor>): LoadResult<Cursor, T> =
        when (val outcome = load.invoke(params.key)) {
            is Outcome.Success -> outcome.value.toLoadResult(params.key)
            is Outcome.Failure -> LoadResult.Error(SessionErrorException(outcome.error))
        }

    override fun getRefreshKey(state: PagingState<Cursor, T>): Cursor? = null
}

/** Turns this page, fetched with [requested], into a Paging result that cannot loop on itself. */
internal fun <T : Any> Page<T>.toLoadResult(requested: Cursor?): PagingSource.LoadResult<Cursor, T> {
    val isStuck = items.isEmpty() && next == requested
    return PagingSource.LoadResult.Page(
        data = items,
        prevKey = requested?.let { previous },
        nextKey = if (isStuck) null else next,
    )
}
