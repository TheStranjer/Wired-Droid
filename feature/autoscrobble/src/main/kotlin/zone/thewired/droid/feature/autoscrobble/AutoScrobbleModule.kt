package zone.thewired.droid.feature.autoscrobble

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton

/**
 * Says what the media listener reports to, who holds the contest between players, how listens to check are shown, how
 * the listener's access is read, how the listener is recovered, how staying alive is checked, how the app keeps
 * listening and how apps are named.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object AutoScrobbleModule {
    /** Where the media listener reports: the auto-scrobbler. */
    @Provides
    fun snapshotSink(scrobbler: AutoScrobbler): PlaySnapshotSink = scrobbler

    /** Where the players compete to count: the auto-scrobbler. */
    @Provides
    fun playerContest(scrobbler: AutoScrobbler): PlayerContest = scrobbler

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

    /** Asks the system to bind the media listener again. */
    @Provides
    fun listenerRebinder(
        @ApplicationContext context: Context,
    ): ListenerRebinder = SystemListenerRebinder(context)

    /** Checks the media listener and recovers it. */
    @Provides
    fun listenerRecovery(recovery: DefaultListenerRecovery): ListenerRecovery = recovery

    /** Reads from the system whether the app may stay alive. */
    @Provides
    fun stayRunningChecks(
        @ApplicationContext context: Context,
    ): StayRunningChecks = SystemStayRunningChecks(context)

    /** Starts and stops the keep-listening service. */
    @Provides
    @Singleton
    fun keepListening(
        @ApplicationContext context: Context,
        settings: AutoScrobbleRepository,
        @ApplicationScope scope: CoroutineScope,
        log: LogSink,
    ): KeepListening = DefaultKeepListening(context = context, settings = settings, scope = scope, log = log)

    /** Names apps as the package manager does. */
    @Provides
    fun playerLabels(
        @ApplicationContext context: Context,
    ): PlayerLabels = PackageManagerPlayerLabels(context)
}
