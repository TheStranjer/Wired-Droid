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

    override suspend fun notifications(cursor: Cursor?): Outcome<Page<Notification>> {
        calls += "notifications ${FakeDefaults.label(cursor)}"
        return notifications.invoke(cursor)
    }
}
