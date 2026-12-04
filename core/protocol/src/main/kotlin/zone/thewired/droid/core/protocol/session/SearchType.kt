package zone.thewired.droid.core.protocol.session

/** How many results of one kind a page of search results holds at most. */
public const val SEARCH_PAGE_SIZE: Int = 20

/** One kind of search result, for asking a page of that kind only. */
public enum class SearchType {
    /** Accounts. */
    Accounts,

    /** Posts. */
    Posts,

    /** Hashtags. */
    Hashtags,
}
