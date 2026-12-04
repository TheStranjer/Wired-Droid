package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Notification

/**
 * Reading the signed-in account's notifications.
 */
public interface NotificationApi {
    /** One page of notifications, starting at [cursor] or at the newest when null. */
    public suspend fun notifications(cursor: Cursor?): Outcome<Page<Notification>>

    /** How many notifications the account has not read yet, as the server counts them. */
    public suspend fun unreadCount(): Outcome<Int>

    /**
     * The id of the newest notification the account has read, as the server's read marker says; null when nothing
     * was ever marked or the server keeps no marker.
     */
    public suspend fun readMarker(): Outcome<String?>

    /** Tells the server the account has read every notification up to and including [notificationId]. */
    public suspend fun markRead(notificationId: String): Outcome<Unit>
}
