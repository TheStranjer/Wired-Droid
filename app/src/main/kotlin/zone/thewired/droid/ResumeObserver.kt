package zone.thewired.droid

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import zone.thewired.droid.core.data.refresh.ResumeWatch

/** Tells [watch] when the whole app (every activity) goes to the background and comes back. */
class ResumeObserver(
    /** What is told about both moments. */
    private val watch: ResumeWatch,
) : DefaultLifecycleObserver {
    override fun onStart(owner: LifecycleOwner) {
        watch.onForeground()
    }

    override fun onStop(owner: LifecycleOwner) {
        watch.onBackground()
    }
}
