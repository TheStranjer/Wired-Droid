package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.protocol.activitypub.api.withCursor

/** The page number [cursor] points at: its `page` parameter, or 1 for the first page. */
internal fun pageNumber(cursor: Cursor?): Int =
    mapOf("page" to "1").withCursor(cursor).getValue("page").toIntOrNull() ?: 1

/** The cursor of the page after [page], or null when [page] pages of [pageSize] items already cover [total]. */
internal fun nextPage(
    page: Int,
    pageSize: Int,
    total: Int,
): Cursor? = Cursor(value = "page=${page + 1}").takeIf { page * pageSize < total }
