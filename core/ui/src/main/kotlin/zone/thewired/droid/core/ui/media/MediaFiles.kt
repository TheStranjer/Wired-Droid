package zone.thewired.droid.core.ui.media

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import zone.thewired.droid.core.model.MediaAttachment
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** The folder in the app's Download folder that holds the file being shared. */
private const val SHARED_DIRECTORY = "shared-media"

/** How often a download being shared is asked how it is doing. */
private val POLL_INTERVAL = 500.milliseconds

/** How long a download being shared may take before it is given up on. */
private val SHARE_TIMEOUT = 5.minutes

/** Whether [url] is fetched over https, the only kind of address this app downloads from. */
internal fun isHttps(url: String): Boolean = url.startsWith(prefix = "https://", ignoreCase = true)

/** Saves attachments to the shared storage folders, and downloads them to share as files. */
public class MediaFiles(
    /** Gives the app's files folder and the package name. */
    private val context: Context,
    /** Does the downloading. */
    private val queue: DownloadQueue = SystemDownloadQueue(context),
    /** The uri another app reads a file through. */
    private val uriFor: (File) -> Uri = { FileProvider.getUriForFile(context, "${context.packageName}.media", it) },
) {
    /** Starts saving [media] to shared storage; the result says where, or that it could not start. */
    public fun save(media: MediaAttachment): SaveResult {
        if (!isHttps(media.url)) return SaveResult.Refused
        val name = mediaFileName(media)
        val folder = mediaFolder(media.type)
        val target = DownloadTarget.Shared(folder = folder, subPath = "$MEDIA_SUBFOLDER/$name")
        return try {
            queue.enqueue(MediaDownload(url = media.url, title = name, target = target)).run {
                SaveResult.Started("$folder/$MEDIA_SUBFOLDER")
            }
        } catch (ignored: IllegalArgumentException) {
            SaveResult.Refused
        }
    }

    /** Downloads [media] into the app's files and returns a share sheet offering the file, or null when that failed. */
    public suspend fun shareIntent(media: MediaAttachment): Intent? {
        val directory = if (isHttps(media.url)) sharedDirectory() else null
        val name = mediaFileName(media)
        return if (directory != null && download(media, directory, name)) {
            chooser(media, name, uriFor(File(directory, name)))
        } else {
            null
        }
    }

    /** The folder the shared file goes in, emptied of old files, or null when the app has no files folder. */
    private fun sharedDirectory(): File? {
        val root = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val directory = root?.let { File(it, SHARED_DIRECTORY) }
        directory?.listFiles()?.forEach { it.delete() }
        return directory
    }

    /** Downloads [media] as [name] into [directory] and says whether the file arrived. */
    private suspend fun download(
        media: MediaAttachment,
        directory: File,
        name: String,
    ): Boolean {
        val target = DownloadTarget.AppFiles("${directory.name}/$name")
        val id =
            try {
                queue.enqueue(MediaDownload(url = media.url, title = name, target = target))
            } catch (ignored: IllegalArgumentException) {
                return false
            }
        return awaitFinish(id) == DownloadState.Done
    }

    /** A share sheet that offers the file at [uri], called [name], as a file of the type of [media]. */
    private fun chooser(
        media: MediaAttachment,
        name: String,
        uri: Uri,
    ): Intent {
        val send =
            Intent(Intent.ACTION_SEND)
                .setType(mediaMimeType(media.type))
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(name, uri)
        return Intent.createChooser(send, null)
    }

    /** Waits until download [id] is no longer running and returns how it ended, or null when it took too long. */
    private suspend fun awaitFinish(id: Long): DownloadState? =
        withTimeoutOrNull(SHARE_TIMEOUT) {
            var state = queue.state(id)
            while (state == DownloadState.Running) {
                delay(POLL_INTERVAL)
                state = queue.state(id)
            }
            state
        }
}

/** What came of asking to save a file. */
public sealed interface SaveResult {
    /** The download started; [folder] is shown to the reader, for example `Pictures/Wired Droid`. */
    public data class Started(
        /** The folder the file is saved in. */
        val folder: String,
    ) : SaveResult

    /** The download was not started: the address is not https, or the system would not take it. */
    public data object Refused : SaveResult
}
