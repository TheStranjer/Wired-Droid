package zone.thewired.droid.core.ui.media

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the queue that hands downloads to the system's download manager. */
@RunWith(AndroidJUnit4::class)
class SystemDownloadQueueTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val queue = SystemDownloadQueue(context)

    @Test
    fun `queues a download into a shared folder`() {
        val id =
            queue.enqueue(
                MediaDownload(
                    url = "https://x.test/a.png",
                    title = "a.png",
                    target =
                        DownloadTarget.Shared(folder = Environment.DIRECTORY_PICTURES, subPath = "Wired Droid/a.png"),
                ),
            )
        val request = shadowOf(shadowOf(manager).getRequest(id))
        assertEquals("https://x.test/a.png", request.uri.toString())
        assertEquals("a.png", request.title.toString())
        assertEquals("Wired Droid/a.png", request.destination?.path?.substringAfter("/Pictures/"))
        assertEquals(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED, request.notificationVisibility)
    }

    @Test
    fun `queues a download into the app files`() {
        val id =
            queue.enqueue(
                MediaDownload(
                    url = "https://x.test/a.png",
                    title = "a.png",
                    target = DownloadTarget.AppFiles("shared-media/a.png"),
                ),
            )
        val shadow = shadowOf(shadowOf(manager).getRequest(id))
        assertEquals(DownloadManager.Request.VISIBILITY_HIDDEN, shadow.notificationVisibility)
        assertEquals("shared-media/a.png", shadow.destination?.path?.substringAfter("/Download/"))
        assertEquals(DownloadState.Running, queue.state(id))
        shadow.status = DownloadManager.STATUS_SUCCESSFUL
        assertEquals(DownloadState.Done, queue.state(id))
    }

    @Test
    fun `an unknown download has failed`() {
        assertEquals(DownloadState.Failed, queue.state(404L))
    }

    @Test
    fun `maps each manager status`() {
        assertEquals(DownloadState.Done, downloadStateOf(DownloadManager.STATUS_SUCCESSFUL))
        assertEquals(DownloadState.Failed, downloadStateOf(DownloadManager.STATUS_FAILED))
        assertEquals(DownloadState.Failed, downloadStateOf(null))
        assertEquals(DownloadState.Running, downloadStateOf(DownloadManager.STATUS_RUNNING))
        assertEquals(DownloadState.Running, downloadStateOf(DownloadManager.STATUS_PENDING))
    }
}
