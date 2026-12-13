package zone.thewired.droid.feature.admin.emoji

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** Provides the reader that opens the files the admin screens upload. */
@Module
@InstallIn(SingletonComponent::class)
internal object AdminFileReaderModule {
    /** A reader that goes through the app's content resolver, on its default IO threads. */
    @Provides
    fun fileReader(
        @ApplicationContext context: Context,
    ): AdminFileReader = ContentResolverAdminFileReader(resolver = context.contentResolver)
}
