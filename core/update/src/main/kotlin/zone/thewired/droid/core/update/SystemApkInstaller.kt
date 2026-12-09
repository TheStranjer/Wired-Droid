package zone.thewired.droid.core.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.File
import java.io.IOException

/** The name of the one file written into an install session. */
private const val SESSION_FILE_NAME = "update.apk"

/** Installs through Android's [PackageInstaller], as the app that [context] belongs to. */
internal class SystemApkInstaller(
    private val context: Context,
) : ApkInstaller {
    override fun install(file: File) {
        try {
            commit(file)
        } catch (e: IOException) {
            InstallResults.post(InstallOutcome.Failed(e.message))
        }
    }

    /** Copies [file] into a new install session and commits it. */
    private fun commit(file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        installer.openSession(installer.createSession(params)).use { session ->
            session.openWrite(SESSION_FILE_NAME, 0, file.length()).use { out ->
                file.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            session.commit(statusReceiver().intentSender)
        }
    }

    /** Where the system sends how the session went: [InstallResultReceiver]. */
    private fun statusReceiver(): PendingIntent {
        // The system adds the status to the intent, so it must be mutable; before Android 12 it always is.
        val mutability =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
        return PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, InstallResultReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or mutability,
        )
    }
}
