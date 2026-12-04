package zone.thewired.droid.core.data.notifications

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification

/** Drops displayed notifications the account has read, so the displayed store stays small and current. */
public fun interface NotificationEviction {
    /**
     * Evicts [account]'s displayed notifications that [notifications] show as seen, that are at or below
     * [lastReadId] when it is known, or that were added more than a day ago.
     */
    public suspend fun evict(
        account: AccountKey,
        notifications: List<Notification>,
        lastReadId: String?,
    )
}
