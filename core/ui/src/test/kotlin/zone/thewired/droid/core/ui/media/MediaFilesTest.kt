package zone.thewired.droid.core.ui.media

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.ui.media.MediaTestDoubles.FakeDownloadQueue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Where the saved image goes inside Pictures. */
private const val SUBPATH = "Wired Droid/ab12.png"

/** Tests saving and sharing with a fake download queue. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class MediaFilesTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val sharedDirectory = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "shared-media")

    private fun files(queue: FakeDownloadQueue) =
        MediaFiles(context = context, queue = queue, uriFor = { Uri.fromFile(it) })

    @Test
    fun `saves an image to Pictures`() {
        val queue = FakeDownloadQueue()
        val result = files(queue).save(attachment("https://x.test/media/ab12.png?x=1"))
        assertEquals(SaveResult.Started("Pictures/Wired Droid"), result)
        assertEquals(
            listOf(
                MediaDownload(
                    url = "https://x.test/media/ab12.png?x=1",
                    title = "ab12.png",
                    target = DownloadTarget.Shared(folder = Environment.DIRECTORY_PICTURES, subPath = SUBPATH),
                ),
            ),
            queue.requests,
        )
    }

    @Test
    fun `refuses to save over plain http`() {
        val queue = FakeDownloadQueue()
        assertEquals(SaveResult.Refused, files(queue).save(attachment("http://x.test/ab12.png")))
        assertTrue(queue.requests.isEmpty())
    }

    @Test
    fun `refuses a save the system rejects`() {
        val queue = FakeDownloadQueue(failure = IllegalArgumentException("bad"))
        assertEquals(SaveResult.Refused, files(queue).save(attachment("https://x.test/ab12.png")))
    }

    @Test
    fun `shares the file once it is downloaded`() =
        runTest {
            val queue = FakeDownloadQueue(listOf(DownloadState.Running, DownloadState.Running, DownloadState.Done))
            val chooser = files(queue).shareIntent(attachment("https://x.test/media/clip.mp4", MediaType.Video))
            assertEquals(Intent.ACTION_CHOOSER, chooser?.action)
            assertEquals(1000, currentTime)
            @Suppress("DEPRECATION")
            val send = chooser?.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            assertEquals("video/*", send?.type)
            @Suppress("DEPRECATION")
            val stream = send?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            assertEquals(Uri.fromFile(File(sharedDirectory, "clip.mp4")), stream)
            assertTrue(send!!.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            assertEquals(
                DownloadTarget.AppFiles("shared-media/clip.mp4"),
                queue.requests.single().target,
            )
        }

    @Test
    fun `gives nothing when the download fails`() =
        runTest {
            val queue = FakeDownloadQueue(listOf(DownloadState.Running, DownloadState.Failed))
            assertNull(files(queue).shareIntent(attachment("https://x.test/a.png")))
        }

    @Test
    fun `gives nothing after five minutes of downloading`() =
        runTest {
            val queue = FakeDownloadQueue(listOf(DownloadState.Running))
            assertNull(files(queue).shareIntent(attachment("https://x.test/a.png")))
            assertEquals(5 * 60 * 1000L, currentTime)
        }

    @Test
    fun `gives nothing for plain http`() =
        runTest {
            val queue = FakeDownloadQueue()
            assertNull(files(queue).shareIntent(attachment("http://x.test/a.png")))
            assertTrue(queue.requests.isEmpty())
        }

    @Test
    fun `gives nothing when the system rejects the address`() =
        runTest {
            val queue = FakeDownloadQueue(failure = IllegalArgumentException("bad"))
            assertNull(files(queue).shareIntent(attachment("https://x.test/a.png")))
        }

    @Test
    fun `deletes old shared files first`() =
        runTest {
            sharedDirectory.mkdirs()
            val old = File(sharedDirectory, "old.png").apply { writeText("old") }
            assertTrue(old.exists())
            assertNotNull(files(FakeDownloadQueue()).shareIntent(attachment("https://x.test/a.png")))
            assertFalse(old.exists())
        }
}
