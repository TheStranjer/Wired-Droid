package zone.thewired.droid.feature.scrobble

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.trackinfo.TrackLookup
import zone.thewired.droid.core.trackinfo.TrackLookupChain

/** The track lookups of the app, each added by its own module with `@IntoSet`, and the chain that tries them. */
@Module
@InstallIn(SingletonComponent::class)
internal interface ScrobbleLookupModule {
    /** Declares the set, so it may be empty. */
    @Multibinds
    fun lookups(): Set<TrackLookup>

    /** Provides the chain. */
    companion object {
        /** The chain over every lookup, logging to [log]. */
        @Provides
        fun chain(
            lookups: Set<@JvmSuppressWildcards TrackLookup>,
            log: LogSink,
        ): TrackLookupChain = TrackLookupChain(lookups = lookups, log = log)
    }
}
