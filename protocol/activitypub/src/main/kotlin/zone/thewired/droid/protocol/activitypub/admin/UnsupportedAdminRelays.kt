package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The relays of a server family without a relay admin API: every call is unsupported. */
internal object UnsupportedAdminRelays : AdminRelaysApi {
    /** Unsupported: the server has no relay admin API. */
    override suspend fun relays(): Outcome<List<AdminRelay>> = UNSUPPORTED

    /** Unsupported: the server has no relay admin API. */
    override suspend fun follow(address: String): Outcome<AdminRelay> = UNSUPPORTED

    /** Unsupported: the server has no relay admin API. */
    override suspend fun unfollow(
        actor: String,
        isForced: Boolean,
    ): Outcome<Unit> = UNSUPPORTED
}
