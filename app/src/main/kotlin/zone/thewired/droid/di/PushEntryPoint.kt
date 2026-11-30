package zone.thewired.droid.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.push.PushEvents
import zone.thewired.droid.core.push.PushRegistrar

/** Gives the application and the push service what Hilt cannot inject into them. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface PushEntryPoint {
    /** Turns push on and off; started with the app. */
    fun pushRegistrar(): PushRegistrar

    /** What the push service hands each event to. */
    fun pushEvents(): PushEvents
}
