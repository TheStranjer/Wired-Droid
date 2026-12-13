package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.protocol.admin.AdminModerationLogApi
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.admin.PLEROMA_ADMIN_ROOT
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import kotlin.time.Instant

/** Where the admin API keeps its log. */
private const val LOG_PATH = "$PLEROMA_ADMIN_ROOT/moderation_log"

/** How many entries one page holds. */
private const val LOG_PAGE_SIZE = 50

/** The Pleroma dialect's moderation log, through [api]. */
internal class PleromaAdminModerationLog(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminModerationLogApi {
    override suspend fun entries(
        search: String?,
        cursor: Cursor?,
    ): Outcome<Page<AdminLogEntry>> {
        val page = pageNumber(cursor)
        val base = mapOf("page" to page.toString(), "page_size" to LOG_PAGE_SIZE.toString())
        val query = search?.trim()?.takeIf { it.isNotEmpty() }?.let { base + ("search" to it) } ?: base
        return api.get<ModerationLogEntity>(path = LOG_PATH, query = query).map { response ->
            Page(
                items = response.body.items.map { it.toEntry() },
                next = nextPage(page = page, pageSize = LOG_PAGE_SIZE, total = response.body.total),
                previous = null,
            )
        }
    }
}

/** This entry in the neutral model. */
internal fun ModerationLogItemEntity.toEntry(): AdminLogEntry =
    AdminLogEntry(
        id = id.content,
        message = message,
        action = (data["action"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
        actor = ((data["actor"] as? JsonObject)?.get("nickname") as? JsonPrimitive)?.contentOrNull,
        time = Instant.fromEpochSeconds(time),
    )
