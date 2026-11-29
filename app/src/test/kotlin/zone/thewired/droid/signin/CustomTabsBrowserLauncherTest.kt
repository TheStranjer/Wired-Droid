package zone.thewired.droid.signin

import android.app.Application
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class CustomTabsBrowserLauncherTest {
    @Test
    fun `launching starts a view intent for the address`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).create().get()
        CustomTabsBrowserLauncher().open(activity, "https://example.social/oauth/authorize?state=s")
        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("https://example.social/oauth/authorize?state=s", started.dataString)
    }
}
