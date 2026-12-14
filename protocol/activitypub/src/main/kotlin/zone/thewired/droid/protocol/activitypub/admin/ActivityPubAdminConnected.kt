package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.session.Outcome

/** The session's Connected report: every call goes to the admin API of the server's family through [families]. */
internal class ActivityPubAdminConnected(
    /** Finds the family and forwards the calls. */
    private val families: AdminFamilies,
) : AdminConnectedApi {
    override suspend fun status(): Outcome<ConnectedStatus> = families.call { it.connected.status() }
}
