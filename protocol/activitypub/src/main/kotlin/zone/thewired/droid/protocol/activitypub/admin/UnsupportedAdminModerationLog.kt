package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.protocol.admin.AdminModerationLogApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The moderation log of a server family without a log API: every call is unsupported. */
internal object UnsupportedAdminModerationLog : AdminModerationLogApi {
    /** Unsupported: the server has no moderation log API. */
    override suspend fun entries(
        search: String?,
        cursor: Cursor?,
    ): Outcome<Page<AdminLogEntry>> = UNSUPPORTED
}
