package zone.thewired.droid.core.datastore

/** Remembers, per account, the newest notification push has already shown. */
public interface PushMarkStore {
    /**
     * The id of the newest notification shown for the account whose `storageKey` is [account], or null when none was.
     */
    public suspend fun lastShown(account: String): String?

    /** Records [notificationId] as the newest notification shown for [account]. */
    public suspend fun setLastShown(
        account: String,
        notificationId: String,
    )

    /** Forgets what was shown for [account], for when it signs out. */
    public suspend fun forget(account: String)
}
