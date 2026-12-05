package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The Warn line written before a rebind. */
private const val REBIND_LINE = "Warn NowPlaying: listener not bound with access on; asking for a rebind"

/** When the listener is checked, what is found, and when a rebind is asked for. */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultListenerRecoveryTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private var isAccessGranted = true
    private var rebinds = 0
    private val connection = ListenerConnection()
    private val log = AutoScrobbleFixtures.RecordingLog()

    /** A recovery on this test's virtual time. */
    private fun TestScope.recovery(): DefaultListenerRecovery =
        DefaultListenerRecovery(
            access = { isAccessGranted },
            connection = connection,
            rebinder = { rebinds += 1 },
            scope = backgroundScope,
            log = log,
        )

    @Test
    fun `has no status before the first check`() =
        runTest {
            assertNull(recovery().status.value)
        }

    @Test
    fun `does not rebind while access is off`() =
        runTest {
            isAccessGranted = false
            val recovery = recovery()

            assertEquals(ListenerStatus.NotGranted, recovery.recheck())
            assertEquals(ListenerStatus.NotGranted, recovery.status.value)
            assertEquals(0, rebinds)
        }

    @Test
    fun `rebinds once when access is on and the listener is not bound`() =
        runTest {
            val recovery = recovery()
            runCurrent()

            assertEquals(ListenerStatus.Stopped, recovery.recheck())
            assertEquals(1, rebinds)
            assertContains(log.lines, REBIND_LINE)
        }

    @Test
    fun `does not rebind a bound listener`() =
        runTest {
            connection.markConnected()
            val recovery = recovery()

            assertEquals(ListenerStatus.Running, recovery.recheck())
            assertEquals(0, rebinds)
        }

    @Test
    fun `follows the connection without rebinding`() =
        runTest {
            val recovery = recovery()
            runCurrent()
            assertEquals(ListenerStatus.Stopped, recovery.status.value)

            connection.markConnected()
            runCurrent()

            assertEquals(ListenerStatus.Running, recovery.status.value)
            assertEquals(0, rebinds)
        }

    @Test
    fun `logs the status only when it changes`() =
        runTest {
            isAccessGranted = false
            val recovery = recovery()
            runCurrent()

            val _ = recovery.recheck()
            val _ = recovery.recheck()
            assertEquals(listOf("Info NowPlaying: listener: NotGranted"), log.lines.toList())

            isAccessGranted = true
            connection.markConnected()
            runCurrent()

            assertEquals(
                listOf("Info NowPlaying: listener: NotGranted", "Info NowPlaying: listener: Running"),
                log.lines.toList(),
            )
        }

    @Test
    fun `checks soon only after the grace`() =
        runTest {
            val recovery = recovery()

            recovery.recheckSoon()
            advanceTimeBy(4_999)
            runCurrent()
            assertEquals(0, rebinds)

            advanceTimeBy(1)
            runCurrent()
            assertEquals(1, rebinds)
        }

    @Test
    fun `two quick requests give one check`() =
        runTest {
            val recovery = recovery()

            recovery.recheckSoon()
            advanceTimeBy(1_000)
            recovery.recheckSoon()
            advanceTimeBy(4_000)
            runCurrent()
            assertEquals(0, rebinds)

            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(1, rebinds)
        }
}
