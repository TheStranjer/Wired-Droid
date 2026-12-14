package zone.thewired.droid.protocol.activitypub.admin.mastodon

import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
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
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.FamilyAdmin
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminAnnouncements
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminConfig
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminConnected
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminEmojiPacks
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminFrontends
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminModerationLog
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminRelays
import zone.thewired.droid.protocol.activitypub.admin.VERIFY_CREDENTIALS_PATH
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Mastodon's admin API. */
internal class MastodonAdmin(
    /** Calls the server. */
    private val api: ApiClient,
    /** The host of the server's own accounts, for handles. */
    localHost: String,
) : FamilyAdmin {
    override val reports: AdminReportsApi = MastodonAdminReports(api = api, localHost = localHost)

    override val users: AdminUsersApi = MastodonAdminUsers(api = api, localHost = localHost)

    override val posts: AdminPostsApi = MastodonAdminPosts

    override val config: AdminConfigApi = UnsupportedAdminConfig

    override val emojiPacks: AdminEmojiPacksApi = UnsupportedAdminEmojiPacks

    override val announcements: AdminAnnouncementsApi = UnsupportedAdminAnnouncements

    override val frontends: AdminFrontendsApi = UnsupportedAdminFrontends

    override val relays: AdminRelaysApi = UnsupportedAdminRelays

    override val stats: AdminStatsApi = MastodonAdminStats(api = api)

    override val moderationLog: AdminModerationLogApi = UnsupportedAdminModerationLog

    override val connected: AdminConnectedApi = UnsupportedAdminConnected

    override suspend fun role(): Outcome<StaffRole> =
        api.get<MastodonOwnAccountEntity>(path = VERIFY_CREDENTIALS_PATH).map { it.body.role.toStaffRole() }
}
