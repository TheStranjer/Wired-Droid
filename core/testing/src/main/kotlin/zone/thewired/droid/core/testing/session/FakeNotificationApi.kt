package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.NotificationApi
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [NotificationApi] whose answers a test sets and whose calls it can read back. */
public class FakeNotificationApi : NotificationApi {
    /** Every call so far, e.g. `notifications null`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [notifications]. */
    public var notifications: suspend (Cursor?) -> Outcome<Page<Notification>> = { UNSUPPORTED }

    /** The answer to [groupedNotifications]. */
    public var groupedNotifications: suspend (Cursor?, Set<NotificationType>) -> Outcome<Page<NotificationGroup>> =
        { _, _ -> UNSUPPORTED }

    /** The answer to [unreadCount]. */
    public var unreadCount: suspend () -> Outcome<Int> = { UNSUPPORTED }

    /** The answer to [readMarker]. */
    public var readMarker: suspend () -> Outcome<String?> = { UNSUPPORTED }

    /** The answer to [markRead]. */
    public var markRead: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [followRequests]. */
    public var followRequests: suspend (Cursor?) -> Outcome<Page<Author>> = { UNSUPPORTED }

    /** The answer to [authorizeFollowRequest]. */
    public var authorizeFollowRequest: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    /** The answer to [rejectFollowRequest]. */
    public var rejectFollowRequest: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun notifications(
        cursor: Cursor?,
        types: Set<NotificationType>,
    ): Outcome<Page<Notification>> {
        calls += "notifications ${FakeDefaults.label(cursor)}${typesLabel(types)}"
        return notifications.invoke(cursor)
    }

    override suspend fun groupedNotifications(
        cursor: Cursor?,
        types: Set<NotificationType>,
    ): Outcome<Page<NotificationGroup>> {
        calls += "groupedNotifications ${FakeDefaults.label(cursor)}${typesLabel(types)}"
        return groupedNotifications.invoke(cursor, types)
    }

    override suspend fun unreadCount(): Outcome<Int> {
        calls += "unreadCount"
        return unreadCount.invoke()
    }

    override suspend fun readMarker(): Outcome<String?> {
        calls += "readMarker"
        return readMarker.invoke()
    }

    override suspend fun markRead(notificationId: String): Outcome<Unit> {
        calls += "markRead $notificationId"
        return markRead.invoke(notificationId)
    }

    override suspend fun followRequests(cursor: Cursor?): Outcome<Page<Author>> {
        calls += "followRequests ${FakeDefaults.label(cursor)}"
        return followRequests.invoke(cursor)
    }

    override suspend fun authorizeFollowRequest(accountId: String): Outcome<Unit> {
        calls += "authorizeFollowRequest $accountId"
        return authorizeFollowRequest.invoke(accountId)
    }

    override suspend fun rejectFollowRequest(accountId: String): Outcome<Unit> {
        calls += "rejectFollowRequest $accountId"
        return rejectFollowRequest.invoke(accountId)
    }

    /** What a call log adds for [types]: their names in alphabetical order, or nothing when it is empty. */
    private fun typesLabel(types: Set<NotificationType>): String {
        if (types.isEmpty()) return ""
        val names = types.map { it.name }.sorted()
        return " types=${names.joinToString(separator = ",")}"
    }
}
