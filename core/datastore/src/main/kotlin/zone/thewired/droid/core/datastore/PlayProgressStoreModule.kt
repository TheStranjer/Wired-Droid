package zone.thewired.droid.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the play progress store and the file it keeps the plays in. */
@Module
@InstallIn(SingletonComponent::class)
internal object PlayProgressStoreModule {
    /** The name of the file, inside the app's DataStore directory, that holds the play progress. */
    private const val PLAY_PROGRESS_FILE = "play_progress"

    /** The DataStore file that holds the progress of the plays under way. */
    @Provides
    @Singleton
    @PlayProgressPreferences
    fun playProgressPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(PLAY_PROGRESS_FILE) }

    /** The store the plays under way are saved in. */
    @Provides
    @Singleton
    fun playProgressStore(
        @PlayProgressPreferences dataStore: DataStore<Preferences>,
    ): PlayProgressStore = DataStorePlayProgressStore(dataStore)
}
