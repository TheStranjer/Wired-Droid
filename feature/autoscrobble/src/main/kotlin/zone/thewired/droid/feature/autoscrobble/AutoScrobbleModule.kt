package zone.thewired.droid.feature.autoscrobble

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.listens.ListenDelivery
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton
import kotlin.time.Clock

/** Provides the auto-scrobbler, which the media listener reports to. */
@Module
@InstallIn(SingletonComponent::class)
internal object AutoScrobbleModule {
    /** The auto-scrobbler; one for the app, so the listener service and the screens share it. */
    @Provides
    @Singleton
    fun autoScrobbler(
        settings: AutoScrobbleRepository,
        accounts: AccountRepository,
        delivery: ListenDelivery,
        clock: Clock,
        @ApplicationScope scope: CoroutineScope,
        log: LogSink,
    ): AutoScrobbler =
        AutoScrobbler(
            settings = settings,
            accounts = accounts,
            delivery = delivery,
            clock = clock,
            scope = scope,
            log = log,
        )

    /** Where the media listener reports: the auto-scrobbler. */
    @Provides
    fun snapshotSink(scrobbler: AutoScrobbler): PlaySnapshotSink = scrobbler
}
