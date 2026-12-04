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

/** Provides the stores push keeps its marks and registrations in, and the file they share. */
@Module
@InstallIn(SingletonComponent::class)
internal object PushStoreModule {
    /** The name of the file, inside the app's DataStore directory, that holds the push marks. */
    private const val PUSH_MARKS_FILE = "push_marks"

    /** The DataStore file that holds the newest notification push has shown per account. */
    @Provides
    @Singleton
    @PushMarkPreferences
    fun pushMarkPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(PUSH_MARKS_FILE) }

    /** The store push reads and records what it has shown through. */
    @Provides
    @Singleton
    fun pushMarkStore(
        @PushMarkPreferences dataStore: DataStore<Preferences>,
    ): PushMarkStore = DataStorePushMarkStore(dataStore)

    /** The store push keeps its registered accounts in, in the same file as the marks. */
    @Provides
    @Singleton
    fun pushRegistrationStore(
        @PushMarkPreferences dataStore: DataStore<Preferences>,
    ): PushRegistrationStore = DataStorePushRegistrationStore(dataStore)
}
