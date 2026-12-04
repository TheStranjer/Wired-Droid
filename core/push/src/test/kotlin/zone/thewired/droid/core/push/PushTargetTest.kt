package zone.thewired.droid.core.push

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Checks where a notification leads, and that an intent carries it. */
@RunWith(AndroidJUnit4::class)
class PushTargetTest {
    private val key = PushTestDoubles.account("1").key

    @Test
    fun `a mention leads to its post`() {
        val mention =
            PushTestDoubles.notification("1").copy(
                type = NotificationType.Mention,
                post = SampleData.post("7"),
                account = SampleData.author("9"),
            )
        val follow = mention.copy(type = NotificationType.Follow, post = null)

        assertEquals(PushTarget(key.storageKey, "7", "9"), mention.pushTarget(key))
        assertEquals(PushTarget(key.storageKey, null, "9"), follow.pushTarget(key))
    }

    @Test
    fun `a target round-trips through an intent`() {
        val full = PushTarget("acct", "7", "9")
        val bare = PushTarget("acct", null, null)

        assertEquals(full, Intent().putPushTarget(full).pushTarget())
        assertEquals(bare, Intent().putPushTarget(bare).pushTarget())
    }

    @Test
    fun `an intent without a target has none`() {
        assertNull(Intent().pushTarget())
    }
}
