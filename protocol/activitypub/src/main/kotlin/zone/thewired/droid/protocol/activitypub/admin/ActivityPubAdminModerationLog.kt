package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.protocol.admin.AdminModerationLogApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The session's moderation log: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminModerationLog(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminModerationLogApi {
    override suspend fun entries(
        search: String?,
        cursor: Cursor?,
    ): Outcome<Page<AdminLogEntry>> = families.call { it.moderationLog.entries(search = search, cursor = cursor) }
}
