package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.NotificationApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.NotificationEntity
import zone.thewired.droid.protocol.activitypub.api.withCursor
import zone.thewired.droid.protocol.activitypub.mapping.toNotification

/** The path of the notification list. */
private const val NOTIFICATIONS_PATH = "/api/v1/notifications"

/** How many notifications one page holds. */
private const val PAGE_SIZE = "30"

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
}
