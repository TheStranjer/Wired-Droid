package zone.thewired.droid.feature.autoscrobble

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService

/** Asks the system to bind the media listener again. */
public fun interface ListenerRebinder {
    /** Asks for the binding to be redone. */
    public fun rebind()
}

/** [ListenerRebinder] through the package manager and the notification listener API. */
internal class SystemListenerRebinder(
    /** The application context. */
    private val context: Context,
    /** Asks the system to rebind [ComponentName]; tests pass a recorder. */
    private val requestRebind: (ComponentName) -> Unit = { NotificationListenerService.requestRebind(it) },
) : ListenerRebinder {
    override fun rebind() {
        val component = ComponentName(context, NowPlayingListener::class.java)
        val packages = context.packageManager
        // Switching the component off and on makes the system drop and redo the binding; MIUI needs it.
        packages.setComponentEnabledSetting(
            component,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
        packages.setComponentEnabledSetting(
            component,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        requestRebind(component)
    }
}
