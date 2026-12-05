package zone.thewired.droid.feature.autoscrobble

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager

/** What the system says about the app being kept alive in the background. */
public interface StayRunningChecks {
    /** Whether battery optimization is off for this app. */
    public fun isBatteryExempt(): Boolean

    /** Whether the phone has MIUI's autostart page. */
    public fun hasAutostartPage(): Boolean
}

/** MIUI's autostart page, in its security centre. */
internal fun autostartIntent(): Intent =
    Intent().setComponent(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
    )

/** [StayRunningChecks] read from [context]'s system services. */
internal class SystemStayRunningChecks(
    /** The app's context. */
    private val context: Context,
) : StayRunningChecks {
    override fun isBatteryExempt(): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    override fun hasAutostartPage(): Boolean = context.packageManager.resolveActivity(autostartIntent(), 0) != null
}
