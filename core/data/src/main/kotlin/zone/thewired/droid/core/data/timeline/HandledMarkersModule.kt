package zone.thewired.droid.core.data.timeline

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the record of the marker versions already dealt with. */
@Module
@InstallIn(SingletonComponent::class)
internal object HandledMarkersModule {
    /** The name of the file, inside the app's DataStore directory, that holds the versions. */
    private const val HANDLED_MARKERS_FILE = "handled-markers"

    /** The versions kept in their DataStore file; one instance, as a file has one DataStore. */
    @Provides
    @Singleton
    fun handledMarkers(
        @ApplicationContext context: Context,
    ): HandledMarkers =
        DataStoreHandledMarkers(
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(HANDLED_MARKERS_FILE) },
        )
}
