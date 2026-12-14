package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Outcome

/** How the server's Connected ranking is doing, for admins. */
public interface AdminConnectedApi {
    /** The current report. */
    public suspend fun status(): Outcome<ConnectedStatus>
}
