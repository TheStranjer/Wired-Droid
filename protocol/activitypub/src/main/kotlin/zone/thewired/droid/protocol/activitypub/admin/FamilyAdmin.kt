package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome

/** One server family's admin API; each admin area adds one member, which every family implements. */
internal interface FamilyAdmin {
    /** Reports. */
    val reports: AdminReportsApi

    /** Accounts. */
    val users: AdminUsersApi

    /** Single posts. */
    val posts: AdminPostsApi

    /** The family's config API. */
    val config: AdminConfigApi

    /** Custom emoji packs. */
    val emojiPacks: AdminEmojiPacksApi

    /** Announcements to every user. */
    val announcements: AdminAnnouncementsApi

    /** The web frontends the server installs and serves. */
    val frontends: AdminFrontendsApi

    /** The relays the server follows. */
    val relays: AdminRelaysApi

    /** Numbers about the server. */
    val stats: AdminStatsApi

    /** The signed-in account's staff role. */
    suspend fun role(): Outcome<StaffRole>
}
