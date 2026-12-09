package zone.thewired.droid.core.update

import java.io.File

/** Installs an APK over this app. */
public interface ApkInstaller {
    /** Hands [file] to Android's package installer; how it went arrives through [InstallResults]. */
    public fun install(file: File)
}
