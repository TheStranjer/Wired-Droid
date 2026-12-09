package zone.thewired.droid.di

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.BuildConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class UpdateEnvironmentModuleTest {
    @Test
    fun `describes this copy of the app`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val environment = UpdateEnvironmentModule.updateEnvironment(application)
        assertEquals(BuildConfig.VERSION_CODE, environment.versionCode)
        assertEquals(BuildConfig.VERSION_NAME, environment.versionName)
        assertEquals(application.packageName, environment.packageName)
        assertNull(environment.installerPackage)
    }
}
