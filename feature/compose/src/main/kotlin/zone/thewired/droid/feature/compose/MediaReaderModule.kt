package zone.thewired.droid.feature.compose

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** Provides the reader that opens the files the composer attaches. */
@Module
@InstallIn(SingletonComponent::class)
internal object MediaReaderModule {
    /** A reader that goes through the app's content resolver, on its default IO threads. */
    @Provides
    fun mediaReader(
        @ApplicationContext context: Context,
    ): MediaReader = ContentResolverMediaReader(resolver = context.contentResolver)
}
