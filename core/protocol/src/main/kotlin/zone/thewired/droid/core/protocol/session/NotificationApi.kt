package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Notification

/**
 * Reading the signed-in account's notifications.
 */
public interface NotificationApi {
    /** One page of notifications, starting at [cursor] or at the newest when null. */
    public suspend fun notifications(cursor: Cursor?): Outcome<Page<Notification>>
}
