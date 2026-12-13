package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The session's announcements: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminAnnouncements(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminAnnouncementsApi {
    override suspend fun announcements(cursor: Cursor?): Outcome<Page<AdminAnnouncement>> =
        families.call { it.announcements.announcements(cursor) }

    override suspend fun announcement(id: String): Outcome<AdminAnnouncement> =
        families.call { it.announcements.announcement(id) }

    override suspend fun create(draft: AdminAnnouncementDraft): Outcome<AdminAnnouncement> =
        families.call { it.announcements.create(draft) }

    override suspend fun update(
        id: String,
        draft: AdminAnnouncementDraft,
    ): Outcome<AdminAnnouncement> = families.call { it.announcements.update(id = id, draft = draft) }

    override suspend fun delete(id: String): Outcome<Unit> = families.call { it.announcements.delete(id) }
}
