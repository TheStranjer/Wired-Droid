package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.session.Outcome

/** The session's relays: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminRelays(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminRelaysApi {
    override suspend fun relays(): Outcome<List<AdminRelay>> = families.call { it.relays.relays() }

    override suspend fun follow(address: String): Outcome<AdminRelay> = families.call { it.relays.follow(address) }

    override suspend fun unfollow(
        actor: String,
        isForced: Boolean,
    ): Outcome<Unit> = families.call { it.relays.unfollow(actor = actor, isForced = isForced) }
}
