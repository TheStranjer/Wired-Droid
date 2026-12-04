package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Reading notification access from the system. */
@RunWith(AndroidJUnit4::class)
class SystemListenerAccessTest {
    @Test
    fun `follows the system's list of enabled listeners`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val access = SystemListenerAccess(context)
        assertFalse(access.isGranted())

        Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            ComponentName(context, NowPlayingListener::class.java).flattenToString(),
        )

        assertTrue(access.isGranted())
    }
}
