package zone.thewired.droid.core.push

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
    private val target = PushTarget("acct", "7", "9")

    /** Gives the test package a launcher activity, which a library has none of. */
    private fun addLauncherActivity() {
        val activity = ComponentName(application, "zone.thewired.droid.core.push.LauncherActivity")
        val packages = shadowOf(application.packageManager)
        packages.addActivityIfNotPresent(activity)
        val filter = IntentFilter(Intent.ACTION_MAIN)
        filter.addCategory(Intent.CATEGORY_LAUNCHER)
        packages.addIntentFilterForActivity(activity, filter)
    }

    /** The intents that tapping each posted notification starts. */
    private fun tapIntents(): List<Intent> =
        shadowOf(manager).allNotifications.map { shadowOf(it.contentIntent).savedIntent }

    @Test
    fun `posts a notice when the permission is granted`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)

        SystemPushNotifier(application).show(notice, target)

        val posted = shadowOf(manager).allNotifications
        assertEquals(1, posted.size)
        assertEquals("hello", posted.single().extras.getString(Notification.EXTRA_TITLE))
        assertNotNull(manager.getNotificationChannel("push"))
    }

    @Test
    fun `posts nothing without the permission`() {
        shadowOf(application).denyPermissions(POST_NOTIFICATIONS)

        SystemPushNotifier(application).show(notice, target)

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun `tapping a notice opens its target`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)
        addLauncherActivity()

        SystemPushNotifier(application).show(notice, target)

        val intent = tapIntents().single()
        assertEquals(target, intent.pushTarget())
        val flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        assertEquals(flags, intent.flags and flags)
    }

    @Test
    fun `two accounts' notices with the same id both stay`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)
        addLauncherActivity()
        val first = PushTarget("a", "7", "9")
        val second = PushTarget("b", "8", "9")
        val shared = notice.copy(notificationId = "183")

        SystemPushNotifier(application).show(shared, first)
        SystemPushNotifier(application).show(shared, second)

        assertEquals(2, shadowOf(manager).allNotifications.size)
        assertEquals(setOf(first, second), tapIntents().map { it.pushTarget() }.toSet())
    }

    @Test
    fun `posts a notice that has no notification id`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)

        SystemPushNotifier(application).show(notice.copy(notificationId = null), target)

        assertEquals(1, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun `the module hands out a notifier`() {
        assertTrue(PushModule.notifier(application) is SystemPushNotifier)
    }
}
