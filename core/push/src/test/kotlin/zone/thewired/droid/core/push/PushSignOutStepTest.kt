package zone.thewired.droid.core.push

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.push.PushTestDoubles.MemoryMarks
import zone.thewired.droid.core.push.PushTestDoubles.account
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class PushSignOutStepTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = account("1").key
    private val marks = MemoryMarks()
    private val step = PushSignOutStep(marks = marks, log = diagnostics.log)

    @Test
    fun `unsubscribes and forgets the mark`() =
        runTest {
            val session = FakeAccountSession(key)
            session.push.unsubscribe = { Outcome.Success(Unit) }
            marks.setLastShown(key.storageKey, "42")

            step.beforeSignOut(key, session)

            assertEquals(listOf("unsubscribe"), session.push.calls)
            assertNull(marks.lastShown(key.storageKey))
        }

    @Test
    fun `without a session it only forgets the mark`() =
        runTest {
            marks.setLastShown(key.storageKey, "42")

            step.beforeSignOut(key, null)

            assertNull(marks.lastShown(key.storageKey))
        }

    @Test
    fun `contributes the push sign-out step`() {
        assertSame(step, PushModule.signOutStep(step))
    }
}
