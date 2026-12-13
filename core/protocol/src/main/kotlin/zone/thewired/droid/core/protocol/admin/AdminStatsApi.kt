package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Outcome
import kotlin.time.Instant

/** Numbers about the server, for admins. */
public interface AdminStatsApi {
    /**
     * The numbers the server keeps. Those that cover a period cover [since] to [until]; others (such as post
     * counts by visibility) are all-time and ignore the period.
     */
    public suspend fun stats(
        since: Instant,
        until: Instant,
    ): Outcome<List<AdminStat>>
}
