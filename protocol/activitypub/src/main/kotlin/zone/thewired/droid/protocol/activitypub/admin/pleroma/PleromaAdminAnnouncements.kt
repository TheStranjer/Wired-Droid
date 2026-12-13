package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.admin.andThen
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.pageQuery

/** Where the admin API keeps announcements. */
private const val ANNOUNCEMENTS_PATH = "$PLEROMA_ADMIN_ROOT/announcements"

/** How many announcements a page holds; matches `pageQuery`'s limit. */
private const val ANNOUNCEMENT_PAGE_SIZE = 20

/** The Pleroma dialect's announcements, through [api]. */
internal class PleromaAdminAnnouncements(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminAnnouncementsApi {
    override suspend fun announcements(cursor: Cursor?): Outcome<Page<AdminAnnouncement>> {
        val query = pageQuery(cursor)
        val offset = query["offset"]?.toIntOrNull() ?: 0
        return api.get<List<AnnouncementEntity>>(path = ANNOUNCEMENTS_PATH, query = query).map { response ->
            val items = response.body.map { it.toAnnouncement() }
            Page(
                items = items,
                next =
                    Cursor(value = "offset=${offset + items.size}")
                        .takeIf { items.size >= ANNOUNCEMENT_PAGE_SIZE },
                previous = null,
            )
        }
    }

    override suspend fun announcement(id: String): Outcome<AdminAnnouncement> =
        api.get<AnnouncementEntity>(path = pathOf(id)).map { it.body.toAnnouncement() }

    override suspend fun create(draft: AdminAnnouncementDraft): Outcome<AdminAnnouncement> =
        api
            .postJson<AnnouncementEntity>(path = ANNOUNCEMENTS_PATH, body = draft.toJson())
            .map { it.body.toAnnouncement() }

    override suspend fun update(
        id: String,
        draft: AdminAnnouncementDraft,
    ): Outcome<AdminAnnouncement> =
        api
            .patchJson<Unit>(path = pathOf(id), body = draft.toJson())
            .andThen { announcement(id) }

    override suspend fun delete(id: String): Outcome<Unit> = api.delete<Unit>(path = pathOf(id)).map { it.body }

    /** The path of the announcement [id]. */
    private fun pathOf(id: String): String = "$ANNOUNCEMENTS_PATH/$id"
}
