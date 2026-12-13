package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED
import kotlin.time.Instant

/** An [AdminStatsApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminStatsApi : AdminStatsApi {
    /** Every call so far, e.g. `stats 2026-11-12T00:00:00Z 2026-12-12T00:00:00Z`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [stats]. */
    public var stats: suspend (Instant, Instant) -> Outcome<List<AdminStat>> = { _, _ -> UNSUPPORTED }

    override suspend fun stats(
        since: Instant,
        until: Instant,
    ): Outcome<List<AdminStat>> {
        calls += "stats $since $until"
        return stats.invoke(since, until)
    }
}
