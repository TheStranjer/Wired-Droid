package zone.thewired.droid.core.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext

/** The package name of the release build, the only build that updates itself. */
private const val RELEASE_PACKAGE = "zone.thewired.droid"

/**
 * The packages of the apps that install and update apps on their own: the F-Droid client (`org.fdroid.fdroid`),
 * its basic variant (`org.fdroid.basic`), Droid-ify (`com.looker.droidify`), Neo Store (`com.machiav3lli.fdroid`),
 * and Obtainium with its F-Droid flavor (`dev.imranr.obtainium`, `dev.imranr.obtainium.fdroid`).
 */
private val STORE_INSTALLERS: Set<String> =
    setOf(
        "org.fdroid.fdroid",
        "org.fdroid.basic",
        "com.looker.droidify",
        "com.machiav3lli.fdroid",
        "dev.imranr.obtainium",
        "dev.imranr.obtainium.fdroid",
    )

/** What the running copy of the app is: which package, which version, and which app installed it. */
public data class UpdateEnvironment(
    /** The application id of the running copy. */
    val packageName: String,
    /** The version code of the running copy. */
    val versionCode: Int,
    /** The version name of the running copy. */
    val versionName: String,
    /** The package of the app that installed this copy, or null when Android does not say. */
    val installerPackage: String?,
)

/** Why this copy never updates itself. */
public enum class UpdateBlocker {
    /** This isn't the release build, such as a debug build; installing the release APK would add a second app. */
    OtherBuild,

    /** An app store or update manager installed this copy and keeps it up to date. */
    StoreInstall,
}

/** Why this copy may not update itself, or null when it may. */
public fun UpdateEnvironment.blocker(): UpdateBlocker? =
    when {
        packageName != RELEASE_PACKAGE -> UpdateBlocker.OtherBuild
        installerPackage in STORE_INSTALLERS -> UpdateBlocker.StoreInstall
        else -> null
    }

/** The package of the app that installed this copy, or null when Android does not say (always null on Android 10). */
public fun installerOf(context: Context): String? = installSourceOf(context)

/**
 * Reads from Android who installed the app that [context], the application context, belongs to, for [installerOf].
 * The qualifier stays on this private function: on a public one it would make Hilt part of the module's API.
 */
private fun installSourceOf(
    @ApplicationContext context: Context,
): String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    } else {
        null
    }
