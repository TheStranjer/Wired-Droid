package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The announcements of a server family without an announcement admin API: every call is unsupported. */
internal object UnsupportedAdminAnnouncements : AdminAnnouncementsApi {
    /** Unsupported: the server has no announcement admin API. */
    override suspend fun announcements(cursor: Cursor?): Outcome<Page<AdminAnnouncement>> = UNSUPPORTED

    /** Unsupported: the server has no announcement admin API. */
    override suspend fun announcement(id: String): Outcome<AdminAnnouncement> = UNSUPPORTED

    /** Unsupported: the server has no announcement admin API. */
    override suspend fun create(draft: AdminAnnouncementDraft): Outcome<AdminAnnouncement> = UNSUPPORTED

    /** Unsupported: the server has no announcement admin API. */
    override suspend fun update(
        id: String,
        draft: AdminAnnouncementDraft,
    ): Outcome<AdminAnnouncement> = UNSUPPORTED

    /** Unsupported: the server has no announcement admin API. */
    override suspend fun delete(id: String): Outcome<Unit> = UNSUPPORTED
}
