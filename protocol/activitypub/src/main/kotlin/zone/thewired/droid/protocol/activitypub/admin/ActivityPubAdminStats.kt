package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.session.Outcome
import kotlin.time.Instant

/** The session's stats: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminStats(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminStatsApi {
    override suspend fun stats(
        since: Instant,
        until: Instant,
    ): Outcome<List<AdminStat>> = families.call { it.stats.stats(since = since, until = until) }
}
