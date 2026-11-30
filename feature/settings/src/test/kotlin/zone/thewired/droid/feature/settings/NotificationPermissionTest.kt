package zone.thewired.droid.feature.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class NotificationPermissionTest {
    @Test
    fun `needs the permission until it is granted`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        assertTrue(needsNotificationPermission(application))
        shadowOf(application).grantPermissions(NOTIFICATION_PERMISSION)
        assertFalse(needsNotificationPermission(application))
    }
}

/** The notification permission's name, spelled out because the constant needs API 33 and tests build for 29. */
internal const val NOTIFICATION_PERMISSION: String = "android.permission.POST_NOTIFICATIONS"
