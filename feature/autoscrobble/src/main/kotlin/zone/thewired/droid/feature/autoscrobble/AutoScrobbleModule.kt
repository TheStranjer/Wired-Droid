package zone.thewired.droid.feature.autoscrobble

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton

/** Provides what the media listener reports to. */
@Module
@InstallIn(SingletonComponent::class)
internal object AutoScrobbleModule {
    /** Where the media listener reports; WD-155 replaces this with the auto-scrobbler. */
    @Provides
    @Singleton
    fun snapshotSink(log: LogSink): PlaySnapshotSink = LoggingSnapshotSink(log)
}
