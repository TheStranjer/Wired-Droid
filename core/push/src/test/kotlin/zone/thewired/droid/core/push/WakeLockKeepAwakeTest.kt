package zone.thewired.droid.core.push

import android.app.Application
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowPowerManager
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Checks the wake lock against Robolectric's power manager. */
@RunWith(AndroidJUnit4::class)
class WakeLockKeepAwakeTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val keepAwake = WakeLockKeepAwake(application)

    /** The wake lock [keepAwake] made. */
    private fun lock(): PowerManager.WakeLock = assertNotNull(ShadowPowerManager.getLatestWakeLock())

    @Test
    fun `acquire holds the wake lock and release lets it go`() {
        keepAwake.acquire()
        assertTrue(lock().isHeld)

        keepAwake.release()
        assertFalse(lock().isHeld)
    }

    @Test
    fun `overlapping work holds the lock until the last release`() {
        keepAwake.acquire()
        keepAwake.acquire()

        keepAwake.release()
        assertTrue(lock().isHeld)

        keepAwake.release()
        assertFalse(lock().isHeld)
    }

    @Test
    fun `releasing a lock that is not held does nothing`() {
        keepAwake.release()

        assertFalse(lock().isHeld)
    }

    @Test
    fun `the module hands out a wake lock`() {
        assertTrue(PushModule.keepAwake(application) is WakeLockKeepAwake)
    }
}
