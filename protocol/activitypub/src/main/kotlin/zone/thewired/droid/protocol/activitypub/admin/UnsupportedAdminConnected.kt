package zone.thewired.droid.protocol.activitypub.admin

import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED

/** The Connected report of a server family without one: every call is unsupported. */
internal object UnsupportedAdminConnected : AdminConnectedApi {
    /** Unsupported: the server has no Connected report. */
    override suspend fun status(): Outcome<ConnectedStatus> = UNSUPPORTED
}
