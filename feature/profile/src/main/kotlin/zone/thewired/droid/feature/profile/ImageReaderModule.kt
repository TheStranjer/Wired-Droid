package zone.thewired.droid.feature.profile

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** Provides the reader that opens the images the profile editor uploads. */
@Module
@InstallIn(SingletonComponent::class)
internal object ImageReaderModule {
    /** A reader that goes through the app's content resolver, on its default IO threads. */
    @Provides
    fun imageReader(
        @ApplicationContext context: Context,
    ): ImageReader = ContentResolverImageReader(resolver = context.contentResolver)
}
