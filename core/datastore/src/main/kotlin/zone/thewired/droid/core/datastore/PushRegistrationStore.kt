package zone.thewired.droid.core.datastore

/** Remembers which accounts are registered for push with the distributor, across restarts (decision 14). */
public interface PushRegistrationStore {
    /** The storage keys of the registered accounts; empty when none or never saved. */
    public suspend fun registered(): Set<String>

    /** Replaces the registered accounts with [accounts], given by storage key. */
    public suspend fun setRegistered(accounts: Set<String>)
}
