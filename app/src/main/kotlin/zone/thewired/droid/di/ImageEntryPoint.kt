package zone.thewired.droid.di

import coil3.ImageLoader
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Gives the application the image loader, which Hilt cannot inject into it. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ImageEntryPoint {
    /** The loader every image in the app is fetched with. */
    fun imageLoader(): ImageLoader
}
