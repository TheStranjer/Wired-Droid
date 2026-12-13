package zone.thewired.droid.feature.admin.stats

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.admin.AdminStatKind
import zone.thewired.droid.feature.admin.R

/** The kinds counted over all time, shown under "posts on this server"; every other kind covers the period. */
internal val ALL_TIME_KINDS: Set<AdminStatKind> =
    setOf(
        AdminStatKind.PublicPosts,
        AdminStatKind.UnlistedPosts,
        AdminStatKind.FollowersOnlyPosts,
        AdminStatKind.DirectPosts,
    )

/** The label of this kind. */
@StringRes
internal fun AdminStatKind.labelRes(): Int =
    when (this) {
        AdminStatKind.PublicPosts -> R.string.admin_stat_public_posts
        AdminStatKind.UnlistedPosts -> R.string.admin_stat_unlisted_posts
        AdminStatKind.FollowersOnlyPosts -> R.string.admin_stat_followers_posts
        AdminStatKind.DirectPosts -> R.string.admin_stat_direct_posts
        AdminStatKind.ActiveUsers -> R.string.admin_stat_active_users
        AdminStatKind.NewUsers -> R.string.admin_stat_new_users
        AdminStatKind.Interactions -> R.string.admin_stat_interactions
        AdminStatKind.OpenedReports -> R.string.admin_stat_opened_reports
        AdminStatKind.ResolvedReports -> R.string.admin_stat_resolved_reports
    }
