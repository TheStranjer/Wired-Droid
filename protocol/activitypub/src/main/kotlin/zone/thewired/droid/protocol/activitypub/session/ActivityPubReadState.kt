package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.MarkerEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MarkersEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.UnreadCountEntity

/** The path of the unread notification count. */
private const val UNREAD_COUNT_PATH = "/api/v1/notifications/unread_count"

/** The path of the read markers. */
internal const val MARKERS_PATH: String = "/api/v1/markers"

/** The most unread notifications counted by listing them. */
private const val COUNT_LIMIT = "40"

/** The HTTP client error statuses. */
private val CLIENT_ERRORS: IntRange = 400..499

/**
 * How far the account has read its notifications: the read marker and the unread count. A server whose unread count
 * fails with a client error gets its count from the read marker.
 */
internal class ActivityPubReadState(
    /** The client every call goes through. */
    val api: ApiClient,
) {
    /** How many notifications the account has not read yet. */
    suspend fun unreadCount(): Outcome<Int> {
        val counted = api.get<UnreadCountEntity>(UNREAD_COUNT_PATH)
        return if (counted is Outcome.Failure && counted.error.meansNoCount()) {
            countFromMarker()
        } else {
            counted.map { it.body.count }
        }
    }

    /** The id of the newest notification the account has read, or null when the server names none. */
    suspend fun readMarker(): Outcome<String?> = marker().map { it?.lastReadId }

    /** Moves the read marker to [notificationId]. */
    suspend fun markRead(notificationId: String): Outcome<Unit> {
        val form = mapOf("notifications[last_read_id]" to listOf(notificationId))
        return api.post<Unit>(path = MARKERS_PATH, form = form).map { }
    }

    /** The notifications read marker; null when the server keeps none. */
    private suspend fun marker(): Outcome<MarkerEntity?> =
        api
            .get<MarkersEntity>(path = MARKERS_PATH, query = mapOf("timeline[]" to "notifications"))
            .map { it.body.notifications }

    /** The unread count worked out from the read marker, for servers without a working count of their own. */
    private suspend fun countFromMarker(): Outcome<Int> =
        when (val marker = marker()) {
            is Outcome.Failure -> marker
            is Outcome.Success -> countPast(marker.value)
        }

    /**
     * How many notifications are newer than [marker]: its own count when it has one, else counted; none when
     * nothing was ever marked.
     */
    private suspend fun countPast(marker: MarkerEntity?): Outcome<Int> {
        val own = marker?.pleroma?.unreadCount
        val lastReadId = marker?.lastReadId
        return when {
            own != null -> Outcome.Success(own)
            lastReadId == null -> Outcome.Success(value = 0)
            else -> countSince(lastReadId)
        }
    }

    /** How many notifications the list holds after [lastReadId], up to one request's worth. */
    private suspend fun countSince(lastReadId: String): Outcome<Int> {
        val query = mapOf("since_id" to lastReadId, "limit" to COUNT_LIMIT)
        return api.get<List<NotificationEntity>>(path = NOTIFICATIONS_PATH, query = query).map { it.body.size }
    }
}

/** Whether this failure of the unread count means the server has no working count: any 4xx but 401, 403 and 429. */
private fun SessionError.meansNoCount(): Boolean {
    val isClientError = this is SessionError.Server && status in CLIENT_ERRORS
    return this == SessionError.NotFound || isClientError
}
