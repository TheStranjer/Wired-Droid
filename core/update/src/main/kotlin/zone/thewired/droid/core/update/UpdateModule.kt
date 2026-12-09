package zone.thewired.droid.core.update

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton

/** Provides the parts of the updater that need the app's shared HTTP client. */
@Module
@InstallIn(SingletonComponent::class)
internal object UpdateModule {
    /** The lookup of the latest release, on the app's HTTP client. */
    @Provides
    @Singleton
    fun releaseLookup(
        http: HttpClient,
        log: LogSink,
    ): ReleaseLookup = ReleaseLookup(http = http, log = log)
}
