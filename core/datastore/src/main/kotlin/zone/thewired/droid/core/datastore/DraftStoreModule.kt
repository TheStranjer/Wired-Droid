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

/** Provides the draft store and the file it keeps the drafts in. */
@Module
@InstallIn(SingletonComponent::class)
internal object DraftStoreModule {
    /** The name of the file, inside the app's DataStore directory, that holds the drafts. */
    private const val DRAFTS_FILE = "drafts"

    /** The DataStore file that holds the drafts. */
    @Provides
    @Singleton
    @DraftPreferences
    fun draftPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(DRAFTS_FILE) }

    /** The store the composer keeps drafts in. */
    @Provides
    @Singleton
    fun draftStore(
        @DraftPreferences dataStore: DataStore<Preferences>,
    ): DraftStore = DataStoreDraftStore(dataStore)
}
