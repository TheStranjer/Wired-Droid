package zone.thewired.droid.core.data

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
import zone.thewired.droid.core.data.signin.DataStorePendingSignInStore
import zone.thewired.droid.core.data.signin.PendingSignInPreferences
import zone.thewired.droid.core.data.signin.PendingSignInStore
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.TokenCipher
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.protocol.ProtocolRegistry
import javax.inject.Singleton

/** Provides the account repository and the session provider. */
@Module
@InstallIn(SingletonComponent::class)
internal object DataModule {
    /** The name of the file, inside the app's DataStore directory, that holds the accounts. */
    private const val ACCOUNTS_FILE = "accounts"

    /** The name of the file, inside the app's DataStore directory, that holds the pending sign-in. */
    private const val PENDING_SIGN_IN_FILE = "pending-sign-in"

    /** The DataStore file that holds the account list. */
    @Provides
    @Singleton
    @AccountPreferences
    fun accountPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(ACCOUNTS_FILE) }

    /** The repository that keeps the accounts in the DataStore file; the one instance behind both interfaces. */
    @Provides
    @Singleton
    fun dataStoreAccountRepository(
        @AccountPreferences dataStore: DataStore<Preferences>,
        tokens: TokenStore,
        settings: AppSettingsRepository,
        cache: TimelineCache,
        impressions: DeviceImpressionDao,
    ): DataStoreAccountRepository =
        DataStoreAccountRepository(
            dataStore = dataStore,
            tokens = tokens,
            settings = settings,
            cache = cache,
            impressions = impressions,
        )

    /** The repository every feature lists and changes the accounts through. */
    @Provides
    fun accountRepository(repository: DataStoreAccountRepository): AccountRepository = repository

    /** Where server checks store what they found. */
    @Provides
    fun accountServerUpdates(repository: DataStoreAccountRepository): AccountServerUpdates = repository

    /** The DataStore file that holds the sign-in waiting for the browser. */
    @Provides
    @Singleton
    @PendingSignInPreferences
    fun pendingSignInPreferences(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(PENDING_SIGN_IN_FILE) }

    /** The store that keeps the sign-in, encrypted, while the user is in the browser. */
    @Provides
    @Singleton
    fun pendingSignInStore(
        @PendingSignInPreferences dataStore: DataStore<Preferences>,
        cipher: TokenCipher,
    ): PendingSignInStore = DataStorePendingSignInStore(dataStore, cipher)

    /** The provider every feature gets account sessions from. */
    @Provides
    @Singleton
    fun sessionProvider(
        registry: ProtocolRegistry,
        tokens: TokenStore,
        accounts: AccountRepository,
    ): SessionProvider = DefaultSessionProvider(registry, tokens, accounts)
}
