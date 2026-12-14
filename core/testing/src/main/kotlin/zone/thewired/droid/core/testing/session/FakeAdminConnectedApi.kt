package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.protocol.admin.AdminConnectedApi
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [AdminConnectedApi] whose answers a test sets and whose calls it can read back. */
public class FakeAdminConnectedApi : AdminConnectedApi {
    /** Every call so far, e.g. `status`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [status]. */
    public var status: suspend () -> Outcome<ConnectedStatus> = { UNSUPPORTED }

    override suspend fun status(): Outcome<ConnectedStatus> {
        calls += "status"
        return status.invoke()
    }
}
