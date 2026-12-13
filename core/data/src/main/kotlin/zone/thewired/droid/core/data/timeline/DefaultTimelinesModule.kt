package zone.thewired.droid.core.data.timeline

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton

/** Provides the record of the timeline each account opens on. */
@Module
@InstallIn(SingletonComponent::class)
internal object DefaultTimelinesModule {
    /** The name of the file, inside the app's DataStore directory, that holds the choices. */
    private const val DEFAULT_TIMELINES_FILE = "default-timelines"

    /** The choices kept in their DataStore file; one instance, as a file has one DataStore. */
    @Provides
    @Singleton
    fun defaultTimelines(
        @ApplicationContext context: Context,
        sessions: SessionProvider,
        log: LogSink,
    ): DefaultTimelines =
        DataStoreDefaultTimelines(
            dataStore =
                PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(DEFAULT_TIMELINES_FILE) },
            sessions = sessions,
            log = log,
        )
}
