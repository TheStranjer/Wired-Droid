package zone.thewired.droid

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import zone.thewired.droid.core.data.refresh.ResumeWatch
import zone.thewired.droid.core.data.timeline.HomeMarkerSync

/** Tells [watch] and [markers] when the whole app (every activity) goes to the background and comes back. */
class ResumeObserver(
    /** What is told about both moments. */
    private val watch: ResumeWatch,
    /** Writes the reading place that waits as soon as the app goes to the background. */
    private val markers: HomeMarkerSync,
) : DefaultLifecycleObserver {
    override fun onStart(owner: LifecycleOwner) {
        markers.onForeground()
        watch.onForeground()
    }

    override fun onStop(owner: LifecycleOwner) {
        watch.onBackground()
        markers.onBackground()
    }
}
