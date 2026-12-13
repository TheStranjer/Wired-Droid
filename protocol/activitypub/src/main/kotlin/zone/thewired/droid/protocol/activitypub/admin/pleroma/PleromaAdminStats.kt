package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatKind
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.time.Instant

/** Where the admin API keeps its stats. */
private const val STATS_PATH = "$PLEROMA_ADMIN_ROOT/stats"

/** The stat each visibility name stands for, in the order they are shown. */
private val VISIBILITY_KINDS: List<Pair<String, AdminStatKind>> =
    listOf(
        "public" to AdminStatKind.PublicPosts,
        "unlisted" to AdminStatKind.UnlistedPosts,
        "private" to AdminStatKind.FollowersOnlyPosts,
        "direct" to AdminStatKind.DirectPosts,
    )

/** The Pleroma dialect's stats, through [api]: post counts by visibility, all-time. */
internal class PleromaAdminStats(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminStatsApi {
    override suspend fun stats(
        since: Instant,
        until: Instant,
    ): Outcome<List<AdminStat>> =
        api
            .get<StatsEntity>(path = STATS_PATH)
            .map { response ->
                VISIBILITY_KINDS.mapNotNull { (name, kind) ->
                    response.body.visibility[name]?.let { AdminStat(kind = kind, value = it) }
                }
            }
}
