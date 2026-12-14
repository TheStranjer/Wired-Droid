package zone.thewired.droid.core.data

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ServerLimits
import kotlin.time.Instant

/** Stores what a fresh look at an account's server found. */
public interface AccountServerUpdates {
    /**
     * Replaces the capabilities and limits of the account [key] with [capabilities] and [limits], stamped
     * [checkedAt] by app version [checkedBy]. Does nothing when there is no such account, for example because it
     * was removed meanwhile.
     */
    public suspend fun updateServer(
        key: AccountKey,
        capabilities: Capabilities,
        limits: ServerLimits,
        checkedAt: Instant,
        checkedBy: Int,
    )
}
