package zone.thewired.droid.core.data.paging

import androidx.paging.Pager
import androidx.paging.PagingConfig
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** Builds a [Pager] over any session list: [load] fetches the page at a cursor, or the newest for null. */
public fun <T : Any> sessionPager(
    pageSize: Int = DEFAULT_PAGE_SIZE,
    load: suspend (Cursor?) -> Outcome<Page<T>>,
): Pager<Cursor, T> =
    Pager(PagingConfig(pageSize = pageSize, enablePlaceholders = false)) {
        OutcomePagingSource(load)
    }

/** How many items a page asks for unless the caller says otherwise. */
private const val DEFAULT_PAGE_SIZE: Int = 20
