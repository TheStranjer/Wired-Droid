package zone.thewired.droid.core.data.connected

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** How long a post must have been in view to count as read. */
public val READ_DWELL: Duration = 4.seconds

/** How far back a seen post still counts when the Connected timeline is refreshed. */
public val SEEN_WINDOW: Duration = 24.hours

/**
 * Orders [posts], whose ids [id] gives, by what the reader has [seen]: the unseen ones first, then those only
 * glanced at, each in their old order. Those in view for [READ_DWELL] or longer are left out.
 */
public fun <T> sinkSeen(
    posts: List<T>,
    id: (T) -> String,
    seen: Map<String, SeenPost>,
): List<T> {
    val (met, unseen) = posts.partition { id(it) in seen }
    return unseen + met.filter { seen.getValue(id(it)).dwell < READ_DWELL }
}
