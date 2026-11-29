package zone.thewired.droid.di

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.BuildConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class DeviceInfoModuleTest {
    @Test
    fun `describes the app version and the device`() {
        val info = DeviceInfoModule.deviceInfo()
        assertEquals(BuildConfig.VERSION_NAME, info.appVersion)
        assertTrue(info.androidVersion.isNotEmpty())
        assertTrue(info.device.isNotBlank())
    }
}
