package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.content.IntentFilter
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What the system says about the app being kept alive. */
@RunWith(AndroidJUnit4::class)
class SystemStayRunningChecksTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val checks = SystemStayRunningChecks(application)

    @Test
    fun `follows the battery optimization exemption`() {
        val power = shadowOf(application.getSystemService(PowerManager::class.java))

        power.setIgnoringBatteryOptimizations(application.packageName, true)
        assertTrue(checks.isBatteryExempt())

        power.setIgnoringBatteryOptimizations(application.packageName, false)
        assertFalse(checks.isBatteryExempt())
    }

    @Test
    fun `finds MIUI's autostart page only where it exists`() {
        assertFalse(checks.hasAutostartPage())

        val page = checkNotNull(autostartIntent().component)
        val packages = shadowOf(application.packageManager)
        packages.addActivityIfNotPresent(page)
        // An explicit intent resolves by its component; the filter makes the activity a complete entry.
        packages.addIntentFilterForActivity(page, IntentFilter())

        assertTrue(checks.hasAutostartPage())
    }

    @Test
    fun `is what the module provides`() {
        assertIs<SystemStayRunningChecks>(AutoScrobbleModule.stayRunningChecks(application))
    }
}
