package zone.thewired.droid.core.push

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import zone.thewired.droid.core.protocol.session.PushNotice
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The notification permission, spelled out because the constant needs API 33. */
private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

/** Checks the notifier against Robolectric's notification manager. */
@RunWith(AndroidJUnit4::class)
class SystemPushNotifierTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val manager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val notice = PushNotice(notificationId = "1", type = "mention", title = "hello", body = "world")

    @Test
    fun `posts a notice when the permission is granted`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)

        SystemPushNotifier(application).show(notice)

        val posted = shadowOf(manager).allNotifications
        assertEquals(1, posted.size)
        assertEquals("hello", posted.single().extras.getString(Notification.EXTRA_TITLE))
        assertNotNull(manager.getNotificationChannel("push"))
    }

    @Test
    fun `posts nothing without the permission`() {
        shadowOf(application).denyPermissions(POST_NOTIFICATIONS)

        SystemPushNotifier(application).show(notice)

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun `posts a notice that has no notification id`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)

        SystemPushNotifier(application).show(notice.copy(notificationId = null))

        assertEquals(1, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun `the module hands out a notifier`() {
        assertTrue(PushModule.notifier(application) is SystemPushNotifier)
    }
}
