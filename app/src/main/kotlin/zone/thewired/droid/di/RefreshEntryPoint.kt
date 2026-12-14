package zone.thewired.droid.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.data.ranking.DeviceTrainer
import zone.thewired.droid.core.data.refresh.ResumeWatch
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.place.ReadingPlaceSync

/** Gives the application and the activity the refresh plumbing, which they cannot have injected. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface RefreshEntryPoint {
    /** The watch of the app going to the background and back. */
    fun resumeWatch(): ResumeWatch

    /** What shares the reading place with the server, and writes it when the app leaves. */
    fun homeMarkerSync(): HomeMarkerSync

    /** What looks for a place read on another device whenever the app comes to the front. */
    fun readingPlaceSync(): ReadingPlaceSync

    /** What trains the on-device ranking models when the app comes to the front. */
    fun deviceTrainer(): DeviceTrainer
}
