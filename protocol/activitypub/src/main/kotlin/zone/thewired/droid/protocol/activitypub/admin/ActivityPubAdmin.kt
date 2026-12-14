package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.admin.AdminApi
import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.admin.AdminModerationLogApi
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.admin.AdminStatsApi
import zone.thewired.droid.core.protocol.admin.AdminUsersApi
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome

/** The session's admin API: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdmin(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminApi {
    override val reports: AdminReportsApi = ActivityPubAdminReports(families)

    override val users: AdminUsersApi = ActivityPubAdminUsers(families)

    override val posts: AdminPostsApi = ActivityPubAdminPosts(families)

    override val config: AdminConfigApi = ActivityPubAdminConfig(families)

    override val emojiPacks: AdminEmojiPacksApi = ActivityPubAdminEmojiPacks(families)

    override val announcements: AdminAnnouncementsApi = ActivityPubAdminAnnouncements(families)

    override val frontends: AdminFrontendsApi = ActivityPubAdminFrontends(families)

    override val relays: AdminRelaysApi = ActivityPubAdminRelays(families)

    override val stats: AdminStatsApi = ActivityPubAdminStats(families)

    override val moderationLog: AdminModerationLogApi = ActivityPubAdminModerationLog(families)

    override val connected: AdminConnectedApi = ActivityPubAdminConnected(families)

    override suspend fun role(): Outcome<StaffRole> = families.call { it.role() }
}
