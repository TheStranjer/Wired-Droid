package zone.thewired.droid.feature.autoscrobble

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.logging.LogSink

/** Gives the listener service what Hilt cannot inject into it. */
@EntryPoint
@InstallIn(SingletonComponent::class)
public interface AutoScrobbleEntryPoint {
    /** Where the service's watcher reports. */
    public fun snapshotSink(): PlaySnapshotSink

    /** The app's log. */
    public fun logSink(): LogSink
}
