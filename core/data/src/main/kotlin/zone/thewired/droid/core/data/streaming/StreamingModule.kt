package zone.thewired.droid.core.data.streaming

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sync.ApplicationScope
import javax.inject.Singleton

/** Provides the hub that shares one streaming connection per account. */
@Module
@InstallIn(SingletonComponent::class)
internal object StreamingModule {
    /** The hub every screen gets its live updates from. */
    @Provides
    @Singleton
    fun streamHub(
        sessions: SessionProvider,
        @ApplicationScope scope: CoroutineScope,
    ): StreamHub = StreamHub(sessions = sessions, scope = scope)
}
