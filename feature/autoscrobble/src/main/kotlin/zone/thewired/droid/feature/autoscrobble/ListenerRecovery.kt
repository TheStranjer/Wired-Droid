package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.flow.StateFlow

/** Checks the media listener and recovers it when access is on but the system has not bound it. */
public interface ListenerRecovery {
    /** The listener's state at the last check; null before the first. */
    public val status: StateFlow<ListenerStatus?>

    /**
     * Checks now; when access is on but the listener is not bound, asks the system to bind it. Answers what it found.
     */
    public fun recheck(): ListenerStatus

    /** [recheck] after a short grace, so a listener the system is still binding after a cold start is not disturbed. */
    public fun recheckSoon()
}
