package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowNotificationListenerService
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the system is asked to bind the listener again. */
@RunWith(AndroidJUnit4::class)
class SystemListenerRebinderTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val component = ComponentName(context, NowPlayingListener::class.java)

    @Test
    fun `leaves the component enabled and asks for a rebind`() {
        val requested = mutableListOf<ComponentName>()

        SystemListenerRebinder(context = context, requestRebind = { requested += it }).rebind()

        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            context.packageManager.getComponentEnabledSetting(component),
        )
        assertEquals(listOf(component), requested)
    }

    @Test
    fun `asks the system by default`() {
        val before = ShadowNotificationListenerService.getRebindRequestCount()

        SystemListenerRebinder(context).rebind()

        assertEquals(before + 1, ShadowNotificationListenerService.getRebindRequestCount())
    }
}
