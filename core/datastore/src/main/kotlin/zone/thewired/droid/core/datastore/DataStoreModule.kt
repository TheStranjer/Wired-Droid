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

/** Provides the encrypted token store and what it is built from. */
@Module
@InstallIn(SingletonComponent::class)
internal object DataStoreModule {
    /** The name of the file, inside the app's DataStore directory, that holds the tokens. */
    private const val TOKENS_FILE = "tokens"

    /** The name of the file, inside the app's DataStore directory, that holds the app settings. */
    private const val SETTINGS_FILE = "settings"

    /** The name of the file, inside the app's DataStore directory, that holds the push marks. */
    private const val PUSH_MARKS_FILE = "push_marks"

    /** The name of the file, inside the app's DataStore directory, that holds the auto-scrobble settings. */
    private const val AUTO_SCROBBLE_FILE = "auto_scrobble"

    /** The name of the file, inside the app's DataStore directory, that holds the drafts. */
    private const val DRAFTS_FILE = "drafts"

    /** The DataStore file that holds the encrypted tokens. */
    @Provides
    @Singleton
    @TokenPreferences
    fun tokenPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(TOKENS_FILE) }

    /** The DataStore file that holds the app settings. */
    @Provides
    @Singleton
    @SettingsPreferences
    fun settingsPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(SETTINGS_FILE) }

    /** The repository every feature reads and changes the app settings through. */
    @Provides
    @Singleton
    fun appSettingsRepository(
        @SettingsPreferences dataStore: DataStore<Preferences>,
    ): AppSettingsRepository = DataStoreAppSettingsRepository(dataStore)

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

    /** The DataStore file that holds the auto-scrobble settings. */
    @Provides
    @Singleton
    @AutoScrobblePreferences
    fun autoScrobblePreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(AUTO_SCROBBLE_FILE) }

    /** The repository the auto-scrobble settings are read and changed through. */
    @Provides
    @Singleton
    fun autoScrobbleRepository(
        @AutoScrobblePreferences dataStore: DataStore<Preferences>,
    ): AutoScrobbleRepository = DataStoreAutoScrobbleRepository(dataStore)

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

    /** The cipher backed by the Android Keystore. */
    @Provides
    @Singleton
    fun tokenCipher(
        @ApplicationContext context: Context,
    ): TokenCipher = TinkTokenCipher(context)

    /** The store every feature reads and writes tokens through. */
    @Provides
    @Singleton
    fun tokenStore(
        @TokenPreferences dataStore: DataStore<Preferences>,
        cipher: TokenCipher,
    ): TokenStore = EncryptedTokenStore(dataStore, cipher)
}
