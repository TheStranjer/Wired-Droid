package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.NotificationApi
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.GroupedNotificationsEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MarkerEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MarkersEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.api.entity.UnreadCountEntity
import zone.thewired.droid.protocol.activitypub.api.pageQuery
import zone.thewired.droid.protocol.activitypub.mapping.toGroups
import zone.thewired.droid.protocol.activitypub.mapping.toNotification
import zone.thewired.droid.protocol.activitypub.mapping.wireName

/** The path of the notification list. */
private const val NOTIFICATIONS_PATH = "/api/v1/notifications"

/** The path of the grouped notification list. */
private const val GROUPED_PATH = "/api/v2/notifications"

/** The query parameter that limits a list to some kinds, sent once per kind. */
private const val TYPES_PARAM = "types[]"

/** The path of the unread notification count. */
private const val UNREAD_COUNT_PATH = "/api/v1/notifications/unread_count"

/** The path of the read markers. */
private const val MARKERS_PATH = "/api/v1/markers"

/** The most unread notifications counted by listing them. */
private const val COUNT_LIMIT = "40"

/** The HTTP client error statuses. */
private val CLIENT_ERRORS: IntRange = 400..499

/**
 * Notifications through the Mastodon client API: the plain list, and the grouped one where the server has it; both
 * can be limited to some kinds. A server whose unread count fails with a client error gets its count from the read
 * marker.
 */
internal class ActivityPubNotifications(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
    /** What the server can do; decides whether notifications can be grouped. */
    val capabilities: Capabilities,
) : NotificationApi {
    override suspend fun notifications(
        cursor: Cursor?,
        types: Set<NotificationType>,
    ): Outcome<Page<Notification>> {
        val localHost = account.server.host
        val answer =
            api.get<List<NotificationEntity>>(
                path = NOTIFICATIONS_PATH,
                query = kindlessPageQuery(cursor),
                repeated = typesQuery(types),
            )
        return answer.map { response ->
            Page(
                items =
                    response.body
                        .map { it.toNotification(localHost) }
                        .filter { types.isEmpty() || it.type in types },
                next = response.next,
                previous = response.previous,
            )
        }
    }

    override suspend fun groupedNotifications(
        cursor: Cursor?,
        types: Set<NotificationType>,
    ): Outcome<Page<NotificationGroup>> {
        if (!capabilities.has(Capability.GroupedNotifications)) {
            return Outcome.Failure(SessionError.Unsupported(capability = Capability.GroupedNotifications))
        }
        val localHost = account.server.host
        val answer =
            api.get<GroupedNotificationsEntity>(
                path = GROUPED_PATH,
                query = kindlessPageQuery(cursor),
                repeated = typesQuery(types),
            )
        return answer.map { response ->
            Page(
                items =
                    response.body
                        .toGroups(localHost)
                        .filter { types.isEmpty() || it.type in types },
                next = response.next,
                previous = response.previous,
            )
        }
    }

    override suspend fun unreadCount(): Outcome<Int> {
        val counted = api.get<UnreadCountEntity>(UNREAD_COUNT_PATH)
        return if (counted is Outcome.Failure && counted.error.meansNoCount()) {
            countFromMarker()
        } else {
            counted.map { it.body.count }
        }
    }

    override suspend fun readMarker(): Outcome<String?> = marker().map { it?.lastReadId }

    override suspend fun markRead(notificationId: String): Outcome<Unit> {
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

/** The page size with the [cursor]'s parameters, except the kinds, which [typesQuery] sends. */
private fun kindlessPageQuery(cursor: Cursor?): Map<String, String> = pageQuery(cursor).filterKeys { it != TYPES_PARAM }

/** The kinds to ask for, by wire name; nothing when [types] is empty. */
private fun typesQuery(types: Set<NotificationType>): Map<String, List<String>> {
    val names = types.mapNotNull { it.wireName() }.sorted()
    return if (names.isEmpty()) emptyMap() else mapOf(TYPES_PARAM to names)
}

/** Whether this failure of the unread count means the server has no working count: any 4xx but 401, 403 and 429. */
private fun SessionError.meansNoCount(): Boolean {
    val isClientError = this is SessionError.Server && status in CLIENT_ERRORS
    return this == SessionError.NotFound || isClientError
}
