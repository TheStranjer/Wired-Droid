package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** The server's announcements to every user, for admins. */
public interface AdminAnnouncementsApi {
    /** One page of announcements from [cursor] (null for the first), newest first, past and future ones included. */
    public suspend fun announcements(cursor: Cursor?): Outcome<Page<AdminAnnouncement>>

    /** The announcement [id]. */
    public suspend fun announcement(id: String): Outcome<AdminAnnouncement>

    /** Posts a new announcement from [draft]. */
    public suspend fun create(draft: AdminAnnouncementDraft): Outcome<AdminAnnouncement>

    /** Replaces the announcement [id] with [draft]; answers it as it now is. */
    public suspend fun update(
        id: String,
        draft: AdminAnnouncementDraft,
    ): Outcome<AdminAnnouncement>

    /** Deletes the announcement [id]. */
    public suspend fun delete(id: String): Outcome<Unit>
}
