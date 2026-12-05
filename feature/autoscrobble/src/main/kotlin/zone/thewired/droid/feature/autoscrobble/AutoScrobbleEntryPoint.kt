package zone.thewired.droid.feature.autoscrobble

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.logging.LogSink

/** Gives the listener service and the application what Hilt cannot inject into them. */
@EntryPoint
@InstallIn(SingletonComponent::class)
public interface AutoScrobbleEntryPoint {
    /** Where the service's watcher reports. */
    public fun snapshotSink(): PlaySnapshotSink

    /** The app's log. */
    public fun logSink(): LogSink

    /** The prompts the application starts. */
    public fun listenPrompts(): ListenPrompts

    /** Where the service reports whether it is bound. */
    public fun listenerConnection(): ListenerConnection

    /** What the application asks to check the media listener. */
    public fun listenerRecovery(): ListenerRecovery

    /** The status line the application starts. */
    public fun statusLog(): AutoScrobbleStatusLog

    /** What the application asks to keep listening. */
    public fun keepListening(): KeepListening
}
