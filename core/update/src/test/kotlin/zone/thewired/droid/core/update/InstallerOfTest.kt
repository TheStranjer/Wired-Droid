package zone.thewired.droid.core.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class InstallerOfTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun install(source: String) {
        shadowOf(context.packageManager).setInstallSourceInfo(context.packageName, source, source)
    }

    @Test
    @Config(sdk = [36])
    fun `names the installer on Android 11 and up`() {
        install("org.fdroid.fdroid")
        assertEquals("org.fdroid.fdroid", installerOf(context))
    }

    @Test
    @Config(sdk = [36])
    fun `is null when no install source is set`() {
        assertNull(installerOf(context))
    }

    @Test
    @Config(sdk = [29])
    fun `is null on Android 10`() {
        assertNull(installerOf(context))
    }
}
