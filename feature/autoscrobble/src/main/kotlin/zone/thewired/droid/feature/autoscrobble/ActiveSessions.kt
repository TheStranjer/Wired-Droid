package zone.thewired.droid.feature.autoscrobble

import android.media.session.MediaController

/** The phone's active media sessions; each call may throw [SecurityException] when access is missing. */
internal interface ActiveSessions {
    /** The sessions active now. */
    fun current(): List<MediaController>

    /** Calls [onChange] with the full list whenever sessions come or go. */
    fun listen(onChange: (List<MediaController>) -> Unit)

    /** Stops calling the listener given to [listen]. */
    fun stopListening()
}
