package zone.thewired.droid

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertIs

@RunWith(AndroidJUnit4::class)
@Config(application = WiredDroidApplication::class)
class WiredDroidApplicationTest {
    @Test
    fun `starts as the hilt application`() {
        assertIs<WiredDroidApplication>(ApplicationProvider.getApplicationContext<Context>())
    }
}
