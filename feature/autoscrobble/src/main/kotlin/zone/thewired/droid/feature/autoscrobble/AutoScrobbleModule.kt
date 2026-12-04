package zone.thewired.droid.feature.autoscrobble

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Says what the media listener reports to. */
@Module
@InstallIn(SingletonComponent::class)
internal object AutoScrobbleModule {
    /** Where the media listener reports: the auto-scrobbler. */
    @Provides
    fun snapshotSink(scrobbler: AutoScrobbler): PlaySnapshotSink = scrobbler
}
