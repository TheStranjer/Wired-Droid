package zone.thewired.droid.protocol.activitypub.api

import io.ktor.http.parseQueryString
import zone.thewired.droid.core.protocol.session.Cursor

/** Matches one `<url>; rel="name"` entry of a `Link` header. */
private val LINK_ENTRY = Regex("""<([^>]*)>\s*;\s*rel="?([A-Za-z]+)"?""")

/** The `rel` of the link to the older page. */
private const val REL_NEXT = "next"

/** The `rel` of the link to the newer page. */
private const val REL_PREVIOUS = "prev"

/** The cursor of the link with the given [rel] in the `Link` header values [headers], or null when none has one. */
internal fun cursorFromLinks(
    headers: List<String>,
    rel: String,
): Cursor? =
    headers
        .asSequence()
        .flatMap { LINK_ENTRY.findAll(it) }
        .firstOrNull { it.groupValues[2].equals(rel, ignoreCase = true) }
        ?.groupValues
        ?.get(1)
        ?.substringBefore('#')
        ?.substringAfter('?', missingDelimiterValue = "")
        ?.takeIf { it.isNotEmpty() }
        ?.let { Cursor(value = it) }

/** The cursor to the older page named by the `Link` header values [headers], or null. */
internal fun nextCursor(headers: List<String>): Cursor? = cursorFromLinks(headers = headers, rel = REL_NEXT)

/** The cursor to the newer page named by the `Link` header values [headers], or null. */
internal fun previousCursor(headers: List<String>): Cursor? = cursorFromLinks(headers = headers, rel = REL_PREVIOUS)

/** These query parameters with the ones [cursor] holds added on top; unchanged when [cursor] is null. */
internal fun Map<String, String>.withCursor(cursor: Cursor?): Map<String, String> {
    if (cursor == null) return this
    val fromCursor =
        parseQueryString(query = cursor.value)
            .entries()
            .associate { (name, values) -> name to values.firstOrNull().orEmpty() }
    return this + fromCursor
}

/** How many items every paged request asks for: the page size the app's pagers use. */
internal const val PAGE_SIZE: String = "20"

/** The query of one page: [PAGE_SIZE] items starting at [cursor], or the newest ones when it is null. */
internal fun pageQuery(cursor: Cursor?): Map<String, String> = mapOf("limit" to PAGE_SIZE).withCursor(cursor)
