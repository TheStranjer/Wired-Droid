package zone.thewired.droid.core.update

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import zone.thewired.droid.core.logging.LogSink
import java.io.File
import javax.inject.Singleton

/** The directory under the app's cache that downloaded updates are kept in. */
private const val DOWNLOAD_DIRECTORY = "updates"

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

    /** Downloading to the cache directory and installing through the system's installer. */
    @Provides
    @Singleton
    fun updateInstallation(
        @ApplicationContext context: Context,
        http: HttpClient,
        log: LogSink,
    ): UpdateInstallation {
        InstallResults.log = log
        return UpdateInstallation(
            downloader =
                ApkDownloader(http = http, directory = File(context.cacheDir, DOWNLOAD_DIRECTORY), log = log),
            installer = SystemApkInstaller(context),
        )
    }
}
