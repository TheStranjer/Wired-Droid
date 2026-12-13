package zone.thewired.droid.feature.admin.stats

import zone.thewired.droid.core.protocol.admin.AdminStat
import zone.thewired.droid.core.protocol.admin.AdminStatKind
import kotlin.time.Clock
import kotlin.time.Instant

/** What the stats tests share. */
internal object StatsFixtures {
    /** A clock that always says noon, 12 December 2026. */
    val clock: Clock =
        object : Clock {
            /** The one moment there is. */
            override fun now(): Instant = Instant.parse("2026-12-12T12:00:00Z")
        }

    /** What a server that counts its posts by visibility sends. */
    val postCounts: List<AdminStat> =
        listOf(
            AdminStat(AdminStatKind.PublicPosts, 1200),
            AdminStat(AdminStatKind.UnlistedPosts, 30),
            AdminStat(AdminStatKind.FollowersOnlyPosts, 12),
            AdminStat(AdminStatKind.DirectPosts, 4),
        )

    /** What a server that measures a period sends. */
    val measures: List<AdminStat> =
        listOf(
            AdminStat(AdminStatKind.ActiveUsers, 23),
            AdminStat(AdminStatKind.NewUsers, 5),
            AdminStat(AdminStatKind.Interactions, 310),
            AdminStat(AdminStatKind.OpenedReports, 2),
            AdminStat(AdminStatKind.ResolvedReports, 1),
        )
}
