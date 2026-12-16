package zone.thewired.droid.core.data.emoji

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton

/** Provides the store of each account's recent emoji. */
@Module
@InstallIn(SingletonComponent::class)
internal object RecentEmojisModule {
    /** The name of the file, inside the app's DataStore directory, that holds the lists. */
    private const val RECENT_EMOJIS_FILE = "recent-emojis"

    /** The lists kept in their DataStore file; one instance, as a file has one DataStore. */
    @Provides
    @Singleton
    fun recentEmojis(
        @ApplicationContext context: Context,
        log: LogSink,
    ): RecentEmojis =
        DataStoreRecentEmojis(
            dataStore =
                PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(RECENT_EMOJIS_FILE) },
            log = log,
        )
}
