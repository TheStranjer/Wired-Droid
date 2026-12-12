package zone.thewired.droid.di

import android.content.Context
import coil3.ImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

/** Provides the image loader that fetches avatars, banners, emoji and media. */
@Module
@InstallIn(SingletonComponent::class)
object ImageModule {
    /**
     * Coil's image loader, fetching over the app's shared OkHttp client and playing animated GIF and WebP
     * images (custom emoji above all).
     */
    @Provides
    @Singleton
    fun imageLoader(
        @ApplicationContext context: Context,
        okHttp: OkHttpClient,
    ): ImageLoader {
        val builder =
            ImageLoader
                .Builder(context)
                .components {
                    add(OkHttpNetworkFetcherFactory(callFactory = { okHttp }))
                    add(AnimatedImageDecoder.Factory())
                }
        return builder.build()
    }
}
