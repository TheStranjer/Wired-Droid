package zone.thewired.droid.feature.autoscrobble

import android.media.session.MediaController
import android.media.session.MediaSession
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowMediaController

/** Robolectric shadows the auto-scrobble tests use. */
object AutoScrobbleShadows {
    /** Robolectric's controller shadow plus a queue, which a session under test does not carry to its controllers. */
    @Implements(MediaController::class)
    class ShadowQueueMediaController : ShadowMediaController() {
        /** The queue the controller reports. */
        var items: List<MediaSession.QueueItem>? = null

        /** Stands in for [MediaController.getQueue]. */
        @Implementation
        fun getQueue(): List<MediaSession.QueueItem>? = items
    }
}
