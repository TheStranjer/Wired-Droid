package zone.thewired.droid.core.data.sync

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.datastore.AppSettingsRepository
import javax.inject.Singleton
import kotlin.time.Clock

/** Provides the settings sync and what it runs on. */
@Module
@InstallIn(SingletonComponent::class)
internal object SyncModule {
    /** The scope of work that lives as long as the app; a failing child does not stop the others. */
    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope = scopeOn()

    /** A scope on [dispatcher] that outlives the failure of any of its children. */
    private fun scopeOn(dispatcher: CoroutineDispatcher = Dispatchers.Default): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatcher)

    /** The wall clock. */
    @Provides
    @Singleton
    fun clock(): Clock = Clock.System

    /** The sync that keeps the local settings and the server's copy alike. */
    @Provides
    @Singleton
    fun settingsSync(
        settings: AppSettingsRepository,
        accounts: AccountRepository,
        sessions: SessionProvider,
        clock: Clock,
        @ApplicationScope scope: CoroutineScope,
    ): SettingsSync =
        SettingsSync(settings = settings, accounts = accounts, sessions = sessions, clock = clock, scope = scope)
}
