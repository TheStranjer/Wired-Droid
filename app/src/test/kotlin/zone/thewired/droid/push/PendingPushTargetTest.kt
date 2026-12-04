package zone.thewired.droid.push

import android.app.Application
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.push.PushTarget
import zone.thewired.droid.core.push.putPushTarget
import zone.thewired.droid.navigation.Notifications
import zone.thewired.droid.navigation.Profile
import zone.thewired.droid.navigation.Thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Checks the waiting push target and where a target leads. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class PendingPushTargetTest {
    private val pending = PendingPushTarget()
    private val target = PushTarget("acct", "7", "9")

    @Test
    fun `takes the target of an intent and forgets it once opened`() {
        pending.receive(Intent().putPushTarget(target))
        assertEquals(target, pending.current.value)

        pending.opened()

        assertNull(pending.current.value)
    }

    @Test
    fun `an intent without a target keeps the waiting one`() {
        pending.receive(Intent().putPushTarget(target))

        pending.receive(Intent())

        assertEquals(target, pending.current.value)
    }

    @Test
    fun `a target leads to the thread, else the profile, else the notifications`() {
        assertEquals(Thread("acct", "7"), target.destination())
        assertEquals(Profile("acct", "9"), target.copy(postId = null).destination())
        assertEquals(Notifications("acct"), target.copy(postId = null, accountId = null).destination())
    }
}
