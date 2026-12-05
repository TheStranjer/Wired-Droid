package zone.thewired.droid.feature.settings

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.time.Instant
import java.time.Instant as JavaInstant

/** The folder in the cache that holds the log file being shared; `res/xml/log_paths.xml` names it too. */
private const val LOG_DIRECTORY = "logs"

/** The name of a diagnostics log file made at [now], stamped in UTC. */
internal fun logFileName(now: Instant): String {
    val stamp =
        JavaInstant
            .ofEpochMilli(now.toEpochMilliseconds())
            .atOffset(ZoneOffset.UTC)
            .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    return "wired-droid-log-$stamp.txt"
}

/** Puts the diagnostics log in a file other apps can be handed. */
internal class LogFiles(
    /** Gives the cache folder and the package name. */
    private val context: Context,
    /** The uri another app reads a file through. */
    private val uriFor: (File) -> Uri = { FileProvider.getUriForFile(context, "${context.packageName}.logs", it) },
) {
    /** Writes [text] to the file [fileName], replacing older logs, and returns a share sheet offering it. */
    fun shareIntent(
        text: String,
        fileName: String,
    ): Intent {
        val directory = File(context.cacheDir, LOG_DIRECTORY)
        directory.mkdirs()
        directory.listFiles()?.forEach { it.delete() }
        val file = File(directory, fileName)
        file.writeText(text = text, charset = Charsets.UTF_8)
        val uri = uriFor(file)
        val send =
            Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, fileName)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(fileName, uri)
        return Intent.createChooser(send, null)
    }
}
