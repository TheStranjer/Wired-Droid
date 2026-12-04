package zone.thewired.droid.core.data.listens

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
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton

/** Provides the listen queue, its delivery and the listens post lists show. */
@Module
@InstallIn(SingletonComponent::class)
internal object ListenModule {
    /** The name of the file, inside the app's DataStore directory, that holds the listen queue. */
    private const val LISTENS_FILE = "listens"

    /** The DataStore file that holds the listen queue. */
    @Provides
    @Singleton
    @ListenPreferences
    fun listenPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(LISTENS_FILE) }

    /** The queue that keeps the listens in the DataStore file. */
    @Provides
    @Singleton
    fun listenQueue(
        @ListenPreferences dataStore: DataStore<Preferences>,
    ): ListenQueue = DataStoreListenQueue(dataStore)

    /** The one delivery of the app, so that its runs never overlap. */
    @Provides
    @Singleton
    fun listenDelivery(
        queue: ListenQueue,
        sessions: SessionProvider,
        log: LogSink,
    ): ListenDelivery = ListenDelivery(queue = queue, sessions = sessions, log = log)

    /** The listens post lists show, filtered by the reader's settings. */
    @Provides
    fun shownListens(listens: SettingsShownListens): ShownListens = listens
}
