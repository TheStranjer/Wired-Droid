package zone.thewired.droid.core.data.interactions

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton

/** Provides the one post store of the app. */
@Module
@InstallIn(SingletonComponent::class)
internal object PostStoreModule {
    /** The store every post list lays the local changes from. */
    @Provides
    @Singleton
    fun postStore(
        sessions: SessionProvider,
        accounts: AccountRepository,
        @ApplicationScope scope: CoroutineScope,
        log: LogSink,
        hub: StreamHub,
    ): PostStore =
        PostStore(
            sessions = sessions,
            scope = scope,
            log = log,
            accounts = accounts.accounts,
            streamEvents = hub::events,
        )
}
