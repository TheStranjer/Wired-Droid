package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminApi
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminApi : AdminApi {
    override val reports: FakeAdminReportsApi = FakeAdminReportsApi()

    override val users: FakeAdminUsersApi = FakeAdminUsersApi()

    override val posts: FakeAdminPostsApi = FakeAdminPostsApi()

    override val config: FakeAdminConfigApi = FakeAdminConfigApi()

    override val emojiPacks: FakeAdminEmojiPacksApi = FakeAdminEmojiPacksApi()

    override val announcements: FakeAdminAnnouncementsApi = FakeAdminAnnouncementsApi()

    override val frontends: FakeAdminFrontendsApi = FakeAdminFrontendsApi()

    override val relays: FakeAdminRelaysApi = FakeAdminRelaysApi()

    override val stats: FakeAdminStatsApi = FakeAdminStatsApi()

    override val moderationLog: FakeAdminModerationLogApi = FakeAdminModerationLogApi()

    override val connected: FakeAdminConnectedApi = FakeAdminConnectedApi()

    /** Every call so far, e.g. `role`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [role]. */
    public var role: suspend () -> Outcome<StaffRole> = { UNSUPPORTED }

    override suspend fun role(): Outcome<StaffRole> {
        calls += "role"
        return role.invoke()
    }
}
