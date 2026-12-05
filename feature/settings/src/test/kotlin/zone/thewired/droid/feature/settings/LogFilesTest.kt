package zone.thewired.droid.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class LogFilesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val logFiles = LogFiles(context = context, uriFor = { Uri.fromFile(it) })
    private val directory = File(context.cacheDir, "logs")

    @Test
    fun `names the file after the time in UTC`() {
        val now = Instant.parse("2026-12-05T14:22:33.456Z")
        assertEquals("wired-droid-log-20261205-142233.txt", logFileName(now))
    }

    @Test
    fun `writes the text to a file in the cache`() {
        val _ = logFiles.shareIntent(text = "line · one\nline two", fileName = "new.txt")
        assertEquals("line · one\nline two", File(directory, "new.txt").readText())
    }

    @Test
    fun `deletes older logs`() {
        val _ = logFiles.shareIntent(text = "old", fileName = "old.txt")
        val _ = logFiles.shareIntent(text = "new", fileName = "new.txt")
        assertFalse(File(directory, "old.txt").exists())
        assertTrue(File(directory, "new.txt").exists())
    }

    @Test
    fun `offers the file in a chooser that lets the receiver read it`() {
        val chooser = logFiles.shareIntent(text = "text", fileName = "new.txt")
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = assertNotNull(chooser.wrappedIntent())
        val uri = Uri.fromFile(File(directory, "new.txt"))
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals(uri, send.streamExtra())
        assertEquals("new.txt", send.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(uri, assertNotNull(send.clipData).getItemAt(0).uri)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    @Test
    fun `can be made with the app's file provider`() {
        val _ = assertNotNull(LogFiles(context))
    }
}
