package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType

/**
 * Reading the signed-in account's notifications, and answering the follow requests they announce.
 */
public interface NotificationApi {
    /**
     * One page of notifications, starting at [cursor] or at the newest when null; only the kinds in [types], or
     * every kind when it is empty.
     */
    public suspend fun notifications(
        cursor: Cursor?,
        types: Set<NotificationType> = emptySet(),
    ): Outcome<Page<Notification>>

    /**
     * One page of notification groups, starting at [cursor] or at the newest when null; only the kinds in [types],
     * or every kind when it is empty. Fails as unsupported where the server cannot group notifications.
     */
    public suspend fun groupedNotifications(
        cursor: Cursor?,
        types: Set<NotificationType> = emptySet(),
    ): Outcome<Page<NotificationGroup>>

    /** How many notifications the account has not read yet, as the server counts them. */
    public suspend fun unreadCount(): Outcome<Int>

    /**
     * The id of the newest notification the account has read, as the server's read marker says; null when nothing
     * was ever marked or the server keeps no marker.
     */
    public suspend fun readMarker(): Outcome<String?>

    /** Tells the server the account has read every notification up to and including [notificationId]. */
    public suspend fun markRead(notificationId: String): Outcome<Unit>

    /** One page of the accounts that asked to follow this one and wait for an answer, starting at [cursor]. */
    public suspend fun followRequests(cursor: Cursor?): Outcome<Page<Author>>

    /** Lets the account whose server id is [accountId] follow this one, answering its request. */
    public suspend fun authorizeFollowRequest(accountId: String): Outcome<Unit>

    /** Turns down the follow request of the account whose server id is [accountId]. */
    public suspend fun rejectFollowRequest(accountId: String): Outcome<Unit>
}
