package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Whether the notification permission still has to be asked for. */
@RunWith(AndroidJUnit4::class)
class NotificationPermissionTest {
    @Test
    fun `needs the permission until it is granted`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        assertTrue(needsNotificationPermission(application))
        // Spelled out because the constant needs API 33.
        shadowOf(application).grantPermissions("android.permission.POST_NOTIFICATIONS")
        assertFalse(needsNotificationPermission(application))
    }
}
