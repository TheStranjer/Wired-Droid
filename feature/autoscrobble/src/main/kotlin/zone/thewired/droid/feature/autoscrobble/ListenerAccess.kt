package zone.thewired.droid.feature.autoscrobble

import android.content.Context
import androidx.core.app.NotificationManagerCompat

/** Whether the reader granted Wired Droid notification access, which reading media sessions needs. */
public fun interface ListenerAccess {
    /** True when the access is on now. */
    public fun isGranted(): Boolean
}

/** [ListenerAccess] read from the system for [context]'s package. */
internal class SystemListenerAccess(
    /** The application context. */
    private val context: Context,
) : ListenerAccess {
    override fun isGranted(): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
}
