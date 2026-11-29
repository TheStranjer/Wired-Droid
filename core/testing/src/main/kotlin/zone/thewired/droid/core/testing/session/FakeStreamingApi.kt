package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.StreamingApi

/** A [StreamingApi] whose stream a test sets and whose calls it can read back. */
public class FakeStreamingApi : StreamingApi {
    /** Every call so far: `events` once per call to [events]. */
    public val calls: MutableList<String> = mutableListOf()

    /** The stream [events] returns; empty by default. */
    public var events: () -> Flow<StreamEvent> = { emptyFlow() }

    override fun events(): Flow<StreamEvent> {
        calls += "events"
        return events.invoke()
    }
}
