package zone.thewired.droid

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import zone.thewired.droid.core.data.ranking.DeviceTrainer
import zone.thewired.droid.core.data.refresh.ResumeWatch
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.feature.autoscrobble.KeepListening
import zone.thewired.droid.feature.autoscrobble.ListenerRecovery
import zone.thewired.droid.place.ReadingPlaceSync

/**
 * Tells [watch], [markers] and [places] when the whole app (every activity) goes to the background and comes back;
 * its first coming to the front is the cold start. Each coming to the front also has [listeners] check the media
 * listener shortly after, [keeper] start the keep-listening service if the reader wants it, and [trainer] train
 * the on-device ranking models that are due.
 */
class ResumeObserver(
    /** What is told about both moments. */
    private val watch: ResumeWatch,
    /** Writes the reading place that waits as soon as the app goes to the background. */
    private val markers: HomeMarkerSync,
    /** Looks for a place read on another device each time the app comes to the front. */
    private val places: ReadingPlaceSync,
    /** Checks the media listener each time the app comes to the front. */
    private val listeners: ListenerRecovery,
    /** Starts the keep-listening service when the reader wants it. */
    private val keeper: KeepListening,
    /** Trains the on-device ranking models when they are due. */
    private val trainer: DeviceTrainer,
) : DefaultLifecycleObserver {
    override fun onStart(owner: LifecycleOwner) {
        markers.onForeground()
        watch.onForeground()
        places.onForeground()
        listeners.recheckSoon()
        keeper.sync()
        trainer.trainIfDue()
    }

    override fun onStop(owner: LifecycleOwner) {
        watch.onBackground()
        markers.onBackground()
    }
}
