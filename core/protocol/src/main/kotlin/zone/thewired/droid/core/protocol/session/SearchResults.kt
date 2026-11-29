package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post

/**
 * What a search found.
 */
public data class SearchResults(
    /** The matching accounts. */
    val accounts: List<Author>,
    /** The matching posts. */
    val posts: List<Post>,
    /** The matching hashtags, without the leading `#`. */
    val hashtags: List<String>,
)
