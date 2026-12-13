package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Outcome

/** The relays the server follows, for admins. */
public interface AdminRelaysApi {
    /** Every relay the server follows or has asked to follow. */
    public suspend fun relays(): Outcome<List<AdminRelay>>

    /** Follows the relay whose actor is at [address] (an address or a host name). */
    public suspend fun follow(address: String): Outcome<AdminRelay>

    /** Stops following the relay [actor]; [isForced] drops it even when it cannot be told. */
    public suspend fun unfollow(
        actor: String,
        isForced: Boolean,
    ): Outcome<Unit>
}
