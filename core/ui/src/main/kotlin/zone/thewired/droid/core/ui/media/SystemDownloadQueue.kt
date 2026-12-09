package zone.thewired.droid.core.ui.media

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment

/** A [DownloadQueue] that hands its downloads to the system's [DownloadManager]. */
internal class SystemDownloadQueue(
    /** Gives the download manager and the app's files folder. */
    private val context: Context,
) : DownloadQueue {
    private val manager: DownloadManager
        get() = context.getSystemService(DownloadManager::class.java)

    override fun enqueue(download: MediaDownload): Long {
        val request = DownloadManager.Request(Uri.parse(download.url)).setTitle(download.title)
        when (val target = download.target) {
            is DownloadTarget.Shared -> {
                request
                    .setDestinationInExternalPublicDir(target.folder, target.subPath)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            }

            is DownloadTarget.AppFiles -> {
                request
                    .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, target.subPath)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN)
            }
        }
        return manager.enqueue(request)
    }

    override fun state(id: Long): DownloadState {
        val query = DownloadManager.Query().setFilterById(id)
        val status =
            manager.query(query).use { cursor ->
                val column = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                if (cursor.moveToFirst()) cursor.getInt(column) else null
            }
        return downloadStateOf(status)
    }
}

/** The state of a download whose manager status is [status], or that the manager has no row for (null). */
internal fun downloadStateOf(status: Int?): DownloadState =
    when (status) {
        DownloadManager.STATUS_SUCCESSFUL -> DownloadState.Done
        DownloadManager.STATUS_FAILED, null -> DownloadState.Failed
        else -> DownloadState.Running
    }
