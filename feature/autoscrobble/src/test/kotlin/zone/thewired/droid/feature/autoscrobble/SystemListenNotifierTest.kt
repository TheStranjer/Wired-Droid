package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import zone.thewired.droid.core.data.listens.PendingListen
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The notification permission, spelled out because the constant needs API 33. */
private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

/** Checks the notifier against Robolectric's notification manager. */
@RunWith(AndroidJUnit4::class)
class SystemListenNotifierTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val manager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val listen: PendingListen = AutoScrobbleTestDoubles.listen("1")

    @Test
    fun `shows a listen to check`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)

        SystemListenNotifier(application).show(listen)

        val posted = shadowOf(manager).allNotifications.single()
        assertEquals("check this listen", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Duvet · bôa", posted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(NotificationManager.IMPORTANCE_HIGH, manager.getNotificationChannel("listens").importance)
    }

    @Test
    fun `shows the title alone without an artist`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)

        SystemListenNotifier(application).show(listen.copy(draft = listen.draft.copy(artist = "")))

        val posted = shadowOf(manager).allNotifications.single()
        assertEquals("Duvet", posted.extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun `shows nothing without the permission`() {
        shadowOf(application).denyPermissions(POST_NOTIFICATIONS)

        SystemListenNotifier(application).show(listen)

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun `cancels a listen's notification`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)
        val notifier = SystemListenNotifier(application)
        notifier.show(listen)

        notifier.cancel(listen.id)

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun `shows the choice`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)

        SystemListenNotifier(application).showChoice()

        val posted = shadowOf(manager).allNotifications.single()
        assertEquals("which app counts?", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(
            "more than one app is playing. tap to pick the one to scrobble.",
            posted.extras.getString(Notification.EXTRA_TEXT),
        )
        assertNotNull(shadowOf(manager).getNotification("player-choice", 0))
    }

    @Test
    fun `cancels the choice`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)
        val notifier = SystemListenNotifier(application)
        notifier.showChoice()

        notifier.cancelChoice()

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun `shows no choice without the permission`() {
        shadowOf(application).denyPermissions(POST_NOTIFICATIONS)

        SystemListenNotifier(application).showChoice()

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }
}
