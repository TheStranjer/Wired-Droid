package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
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
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.GroupedNotificationsEntity
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.api.pageQuery
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.mapping.toGroups
import zone.thewired.droid.protocol.activitypub.mapping.toNotification
import zone.thewired.droid.protocol.activitypub.mapping.wireName

/** The path of the notification list. */
internal const val NOTIFICATIONS_PATH: String = "/api/v1/notifications"

/** The path of the grouped notification list. */
private const val GROUPED_PATH = "/api/v2/notifications"

/** The path of the waiting follow requests. */
private const val FOLLOW_REQUESTS_PATH = "/api/v1/follow_requests"

/** The query parameter that limits a list to some kinds, sent once per kind. */
private const val TYPES_PARAM = "types[]"

/**
 * Notifications through the Mastodon client API: the plain list, and the grouped one where the server has it; both
 * can be limited to some kinds. Also lists and answers the follow requests that wait.
 */
internal class ActivityPubNotifications(
    /** The client every call goes through. */
    val api: ApiClient,
    /** The account the calls are made for. */
    val account: AccountKey,
    /** What the server can do; decides whether notifications can be grouped. */
    val capabilities: Capabilities,
) : NotificationApi {
    /** Reads and moves how far the account has read. */
    private val readState = ActivityPubReadState(api)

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

    override suspend fun unreadCount(): Outcome<Int> = readState.unreadCount()

    override suspend fun readMarker(): Outcome<String?> = readState.readMarker()

    override suspend fun markRead(notificationId: String): Outcome<Unit> = readState.markRead(notificationId)

    override suspend fun followRequests(cursor: Cursor?): Outcome<Page<Author>> {
        val localHost = account.server.host
        val answer = api.get<List<AccountEntity>>(path = FOLLOW_REQUESTS_PATH, query = pageQuery(cursor))
        return answer.map { response ->
            Page(
                items = response.body.map { it.toAuthor(localHost) },
                next = response.next,
                previous = response.previous,
            )
        }
    }

    override suspend fun authorizeFollowRequest(accountId: String): Outcome<Unit> =
        answerFollowRequest(accountId = accountId, answer = "authorize")

    override suspend fun rejectFollowRequest(accountId: String): Outcome<Unit> =
        answerFollowRequest(accountId = accountId, answer = "reject")

    /**
     * Posts [answer] (`authorize` or `reject`) to the follow request of [accountId]; the relationship that comes
     * back is not needed.
     */
    private suspend fun answerFollowRequest(
        accountId: String,
        answer: String,
    ): Outcome<Unit> = api.post<Unit>("$FOLLOW_REQUESTS_PATH/$accountId/$answer").map { }
}

/** The page size with the [cursor]'s parameters, except the kinds, which [typesQuery] sends. */
private fun kindlessPageQuery(cursor: Cursor?): Map<String, String> = pageQuery(cursor).filterKeys { it != TYPES_PARAM }

/** The kinds to ask for, by wire name; nothing when [types] is empty. */
private fun typesQuery(types: Set<NotificationType>): Map<String, List<String>> {
    val names = types.mapNotNull { it.wireName() }.sorted()
    return if (names.isEmpty()) emptyMap() else mapOf(TYPES_PARAM to names)
}
