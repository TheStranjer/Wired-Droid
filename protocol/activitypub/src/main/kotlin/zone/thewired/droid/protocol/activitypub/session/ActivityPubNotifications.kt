package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.NotificationApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.MarkerEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MarkersEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.UnreadCountEntity
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toNotification

/** The path of the notification list. */
private const val NOTIFICATIONS_PATH = "/api/v1/notifications"

/** The path of the unread notification count. */
private const val UNREAD_COUNT_PATH = "/api/v1/notifications/unread_count"

/** The path of the read markers. */
private const val MARKERS_PATH = "/api/v1/markers"

/** How many notifications one page holds. */
private const val PAGE_SIZE = "30"

/** The most unread notifications counted by listing them. */
private const val COUNT_LIMIT = "40"

/** Notifications through the Mastodon client API; always the ungrouped list. */
internal class ActivityPubNotifications(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
) : NotificationApi {
    override suspend fun notifications(cursor: Cursor?): Outcome<Page<Notification>> {
        val query = mapOf("limit" to PAGE_SIZE).withCursor(cursor)
        val localHost = account.server.host
        return api.get<List<NotificationEntity>>(path = NOTIFICATIONS_PATH, query = query).map { response ->
            Page(
                items = response.body.map { it.toNotification(localHost) },
                next = response.next,
                previous = response.previous,
            )
        }
    }

    override suspend fun unreadCount(): Outcome<Int> {
        val counted = api.get<UnreadCountEntity>(UNREAD_COUNT_PATH)
        return if (counted is Outcome.Failure && counted.error == SessionError.NotFound) {
            countFromMarker()
        } else {
            counted.map { it.body.count }
        }
    }

    override suspend fun markRead(notificationId: String): Outcome<Unit> {
        val form = mapOf("notifications[last_read_id]" to listOf(notificationId))
        return api.post<Unit>(path = MARKERS_PATH, form = form).map { }
    }

    /** The unread count worked out from the read marker, for servers without a count of their own. */
    private suspend fun countFromMarker(): Outcome<Int> {
        val query = mapOf("timeline[]" to "notifications")
        return when (val markers = api.get<MarkersEntity>(path = MARKERS_PATH, query = query)) {
            is Outcome.Failure -> markers
            is Outcome.Success -> countPast(markers.value.body.notifications)
        }
    }

    /** How many notifications are newer than [marker]; none when nothing was ever marked. */
    private suspend fun countPast(marker: MarkerEntity?): Outcome<Int> {
        val lastReadId = marker?.lastReadId ?: return Outcome.Success(value = 0)
        val counted = marker.pleroma?.unreadCount
        return if (counted == null) countSince(lastReadId) else Outcome.Success(counted)
    }

    /** How many notifications the list holds after [lastReadId], up to one request's worth. */
    private suspend fun countSince(lastReadId: String): Outcome<Int> {
        val query = mapOf("since_id" to lastReadId, "limit" to COUNT_LIMIT)
        return api.get<List<NotificationEntity>>(path = NOTIFICATIONS_PATH, query = query).map { it.body.size }
    }
}
