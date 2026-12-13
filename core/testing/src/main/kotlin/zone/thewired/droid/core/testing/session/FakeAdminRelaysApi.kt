package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminRelaysApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminRelaysApi : AdminRelaysApi {
    /** Every call so far, e.g. `follow relay.example`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [relays]. */
    public var relays: suspend () -> Outcome<List<AdminRelay>> = { UNSUPPORTED }

    /** The answer to [follow]. */
    public var follow: suspend (String) -> Outcome<AdminRelay> = { UNSUPPORTED }

    /** The answer to [unfollow]. */
    public var unfollow: suspend (String, Boolean) -> Outcome<Unit> = { _, _ -> UNSUPPORTED }

    override suspend fun relays(): Outcome<List<AdminRelay>> {
        calls += "relays"
        return relays.invoke()
    }

    override suspend fun follow(address: String): Outcome<AdminRelay> {
        calls += "follow $address"
        return follow.invoke(address)
    }

    override suspend fun unfollow(
        actor: String,
        isForced: Boolean,
    ): Outcome<Unit> {
        calls += "unfollow $actor $isForced"
        return unfollow.invoke(actor, isForced)
    }
}
