package zone.thewired.droid.feature.autoscrobble

import android.content.Context
import android.content.pm.PackageManager

/** Gives the name people know an app by. */
public fun interface PlayerLabels {
    /** The name of the app [packageName], or the package name itself when the app can't be seen. */
    public fun label(packageName: String): String
}

/** [PlayerLabels] read from the package manager of [context]. */
internal class PackageManagerPlayerLabels(
    /** The application context. */
    private val context: Context,
) : PlayerLabels {
    override fun label(packageName: String): String =
        try {
            val packageManager = context.packageManager
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
        } catch (ignored: PackageManager.NameNotFoundException) {
            packageName
        }
}
