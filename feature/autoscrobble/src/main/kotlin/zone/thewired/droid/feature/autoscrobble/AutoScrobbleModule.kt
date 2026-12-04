package zone.thewired.droid.feature.autoscrobble

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/**
 * Says what the media listener reports to, how listens to check are shown, how its access is read and how apps are
 * named.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object AutoScrobbleModule {
    /** Where the media listener reports: the auto-scrobbler. */
    @Provides
    fun snapshotSink(scrobbler: AutoScrobbler): PlaySnapshotSink = scrobbler

    /** Shows listens to check as system notifications. */
    @Provides
    fun listenNotifier(
        @ApplicationContext context: Context,
    ): ListenNotifier = SystemListenNotifier(context)

    /** Reads from the system whether notification access is on. */
    @Provides
    fun listenerAccess(
        @ApplicationContext context: Context,
    ): ListenerAccess = SystemListenerAccess(context)

    /** Names apps as the package manager does. */
    @Provides
    fun playerLabels(
        @ApplicationContext context: Context,
    ): PlayerLabels = PackageManagerPlayerLabels(context)
}
