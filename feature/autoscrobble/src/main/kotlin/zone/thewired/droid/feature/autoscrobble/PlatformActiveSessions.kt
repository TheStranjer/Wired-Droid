package zone.thewired.droid.feature.autoscrobble

import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager

/** [ActiveSessions] read from [manager], with the access granted to the listener [component]. */
internal class PlatformActiveSessions(
    /** The system's media session manager. */
    private val manager: MediaSessionManager,
    /** The notification listener whose access the calls use. */
    private val component: ComponentName,
) : ActiveSessions {
    /** The listener registered with [manager], or null when not listening. */
    private var listener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    override fun current(): List<MediaController> = manager.getActiveSessions(component)

    override fun listen(onChange: (List<MediaController>) -> Unit) {
        val added =
            MediaSessionManager.OnActiveSessionsChangedListener { controllers -> onChange(controllers.orEmpty()) }
        // No Handler: the listener runs on the calling thread's looper, the service's main thread.
        manager.addOnActiveSessionsChangedListener(added, component)
        listener = added
    }

    override fun stopListening() {
        listener?.let(manager::removeOnActiveSessionsChangedListener)
        listener = null
    }
}
