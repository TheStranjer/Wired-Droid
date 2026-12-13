package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminAnnouncementsApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminAnnouncementsApi : AdminAnnouncementsApi {
    /** Every call so far, e.g. `delete 1`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [announcements]. */
    public var announcements: suspend (Cursor?) -> Outcome<Page<AdminAnnouncement>> = { UNSUPPORTED }

    /** The answer to [announcement]. */
    public var announcement: suspend (String) -> Outcome<AdminAnnouncement> = { UNSUPPORTED }

    /** The answer to [create]. */
    public var create: suspend (AdminAnnouncementDraft) -> Outcome<AdminAnnouncement> = { UNSUPPORTED }

    /** The answer to [update]. */
    public var update: suspend (String, AdminAnnouncementDraft) -> Outcome<AdminAnnouncement> = { _, _ -> UNSUPPORTED }

    /** The answer to [delete]. */
    public var delete: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun announcements(cursor: Cursor?): Outcome<Page<AdminAnnouncement>> {
        calls += "announcements ${cursor?.value ?: "null"}"
        return announcements.invoke(cursor)
    }

    override suspend fun announcement(id: String): Outcome<AdminAnnouncement> {
        calls += "announcement $id"
        return announcement.invoke(id)
    }

    override suspend fun create(draft: AdminAnnouncementDraft): Outcome<AdminAnnouncement> {
        calls += "create ${draft.text}"
        return create.invoke(draft)
    }

    override suspend fun update(
        id: String,
        draft: AdminAnnouncementDraft,
    ): Outcome<AdminAnnouncement> {
        calls += "update $id ${draft.text}"
        return update.invoke(id, draft)
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        calls += "delete $id"
        return delete.invoke(id)
    }
}
