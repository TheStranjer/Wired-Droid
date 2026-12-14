package zone.thewired.droid.protocol.activitypub.admin.wired

import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient

/** Where Wired reports how Connected is doing. */
private const val CONNECTED_STATUS_PATH = "/api/v1/wired/admin/connected"

/** Wired's Connected report, read through [api]. */
internal class WiredAdminConnected(
    /** Calls the server. */
    private val api: ApiClient,
) : AdminConnectedApi {
    override suspend fun status(): Outcome<ConnectedStatus> =
        api.get<ConnectedStatusEntity>(path = CONNECTED_STATUS_PATH).map { it.body.toConnectedStatus() }
}
