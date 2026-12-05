package zone.thewired.droid.core.data.timeline

import zone.thewired.droid.core.model.AccountKey

/**
 * The version of each account's home marker this device has already dealt with: the one it last wrote, restored
 * from, or was told to ignore. A marker still at that version has nothing new to offer (decision 19). Versions
 * only grow, so the last one is enough.
 */
public interface HandledMarkers {
    /** The marker version of [account] dealt with last, or null when none was. */
    public suspend fun version(account: AccountKey): Long?

    /** Notes that the marker [version] of [account] has been dealt with. */
    public suspend fun save(
        account: AccountKey,
        version: Long,
    )
}
