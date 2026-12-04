package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.NotificationApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** A [NotificationApi] whose answers a test sets and whose calls it can read back. */
public class FakeNotificationApi : NotificationApi {
    /** Every call so far, e.g. `notifications null`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [notifications]. */
    public var notifications: suspend (Cursor?) -> Outcome<Page<Notification>> = { UNSUPPORTED }

    /** The answer to [unreadCount]. */
    public var unreadCount: suspend () -> Outcome<Int> = { UNSUPPORTED }

    /** The answer to [readMarker]. */
    public var readMarker: suspend () -> Outcome<String?> = { UNSUPPORTED }

    /** The answer to [markRead]. */
    public var markRead: suspend (String) -> Outcome<Unit> = { UNSUPPORTED }

    override suspend fun notifications(cursor: Cursor?): Outcome<Page<Notification>> {
        calls += "notifications ${FakeDefaults.label(cursor)}"
        return notifications.invoke(cursor)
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
}
