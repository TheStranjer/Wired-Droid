package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertEquals

/** Naming apps from the package manager. */
@RunWith(AndroidJUnit4::class)
class PackageManagerPlayerLabelsTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val labels = PackageManagerPlayerLabels(context)

    @Test
    fun `gives an installed app's label`() {
        val application =
            ApplicationInfo().apply {
                packageName = "com.example.music"
                nonLocalizedLabel = "Example Music"
            }
        shadowOf(context.packageManager).installPackage(
            PackageInfo().apply {
                packageName = "com.example.music"
                applicationInfo = application
            },
        )

        assertEquals("Example Music", labels.label("com.example.music"))
    }

    @Test
    fun `gives the package name of an app it can't see`() {
        assertEquals("com.example.unknown", labels.label("com.example.unknown"))
    }
}
