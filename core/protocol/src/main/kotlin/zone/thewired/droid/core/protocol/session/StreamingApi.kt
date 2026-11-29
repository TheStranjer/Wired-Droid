package zone.thewired.droid.core.protocol.session

import kotlinx.coroutines.flow.Flow

/**
 * Live updates from the server.
 */
public interface StreamingApi {
    /** The server's live updates. Cold: collecting opens the connection and cancelling closes it. */
    public fun events(): Flow<StreamEvent>
}
