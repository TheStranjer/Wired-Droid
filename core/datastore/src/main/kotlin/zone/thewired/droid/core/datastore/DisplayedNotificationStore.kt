package zone.thewired.droid.core.datastore

import kotlin.time.Instant

/** Remembers which notifications were displayed on this phone, per account, and when each was added. */
public interface DisplayedNotificationStore {
    /** The displayed notification ids of [account] (a storage key), each with when it was added. */
    public suspend fun displayed(account: String): Map<String, Instant>

    /** Adds [ids] to [account]'s displayed notifications, each added at [at]. */
    public suspend fun add(
        account: String,
        ids: Collection<String>,
        at: Instant,
    )

    /** Removes [ids] from [account]'s displayed notifications. */
    public suspend fun remove(
        account: String,
        ids: Collection<String>,
    )
}
