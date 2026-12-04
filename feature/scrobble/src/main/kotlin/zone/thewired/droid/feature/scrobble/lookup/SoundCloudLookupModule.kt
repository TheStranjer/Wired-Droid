package zone.thewired.droid.feature.scrobble.lookup

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.ktor.client.HttpClient
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.TrackLookup

/** Adds [SoundCloudLookup] to the app's track lookups. */
@Module
@InstallIn(SingletonComponent::class)
internal object SoundCloudLookupModule {
    /** The SoundCloud lookup, on the app's HTTP client. */
    @Provides
    @IntoSet
    fun soundCloud(
        http: HttpClient,
        log: LogSink,
    ): TrackLookup = SoundCloudLookup(http = http, log = log)
}
