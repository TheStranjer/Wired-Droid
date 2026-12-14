package zone.thewired.droid.protocol.activitypub.admin.pleroma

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
import zone.thewired.droid.protocol.activitypub.admin.UnsupportedAdminConnected
import zone.thewired.droid.protocol.activitypub.admin.VERIFY_CREDENTIALS_PATH
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** The Pleroma-dialect admin API (Pleroma and Akkoma, and Wired underneath its own additions). */
internal class PleromaAdmin(
    /** Calls the server. */
    private val api: ApiClient,
    /** The host of the server's own accounts, for handles. */
    localHost: String,
) : FamilyAdmin {
    override val reports: AdminReportsApi = PleromaAdminReports(api = api, localHost = localHost)

    override val users: AdminUsersApi = PleromaAdminUsers(api = api, localHost = localHost)

    override val posts: AdminPostsApi = PleromaAdminPosts(api = api, localHost = localHost)

    override val config: AdminConfigApi =
        PleromaAdminConfig(
            api = api,
            codec = DialectConfigCodec.PLEROMA,
            fields = DIALECT_CONFIG_FIELDS,
            isPathRequired = false,
        )

    override val emojiPacks: AdminEmojiPacksApi = PleromaAdminEmojiPacks(api = api, localHost = localHost)

    override val announcements: AdminAnnouncementsApi = PleromaAdminAnnouncements(api = api)

    override val frontends: AdminFrontendsApi = PleromaAdminFrontends(api = api)

    override val relays: AdminRelaysApi = PleromaAdminRelays(api = api)

    override val stats: AdminStatsApi = PleromaAdminStats(api = api)

    override val moderationLog: AdminModerationLogApi = PleromaAdminModerationLog(api = api)

    override val connected: AdminConnectedApi = UnsupportedAdminConnected

    override suspend fun role(): Outcome<StaffRole> =
        api.get<PleromaOwnAccountEntity>(path = VERIFY_CREDENTIALS_PATH).map { it.body.pleroma.toStaffRole() }
}
