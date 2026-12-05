package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Checks the keep-listening service and its notification under Robolectric. */
@RunWith(AndroidJUnit4::class)
class KeepListeningServiceTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val manager = application.getSystemService(NotificationManager::class.java)

    /** The service, created and started. */
    private fun started(): KeepListeningService =
        Robolectric
            .buildService(KeepListeningService::class.java)
            .create()
            .startCommand(0, 1)
            .get()

    @Test
    fun `runs in the foreground with a quiet lasting notification`() {
        val notification = assertNotNull(shadowOf(started()).lastForegroundNotification)

        assertEquals("keep_listening", notification.channelId)
        assertEquals("auto-scrobble is listening", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(
            "keeps Wired Droid running so the music you play is recorded",
            notification.extras.getString(Notification.EXTRA_TEXT),
        )
        assertEquals(Notification.FLAG_ONGOING_EVENT, notification.flags and Notification.FLAG_ONGOING_EVENT)
        val channel = manager.getNotificationChannel("keep_listening")
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertEquals("keep listening", channel.name.toString())
    }

    @Test
    fun `opens the app from the notification`() {
        val launcher = ComponentName(application, "zone.thewired.droid.Launcher")
        val packages = shadowOf(application.packageManager)
        packages.addActivityIfNotPresent(launcher)
        packages.addIntentFilterForActivity(
            launcher,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
        )

        val notification = assertNotNull(shadowOf(started()).lastForegroundNotification)

        val opened = shadowOf(notification.contentIntent).savedIntent
        assertEquals(launcher, opened.component)
    }

    @Test
    fun `is started again after the system stops it`() {
        assertEquals(Service.START_STICKY, started().onStartCommand(null, 0, 2))
    }

    @Test
    fun `cannot be bound`() {
        assertNull(started().onBind(null))
    }
}
