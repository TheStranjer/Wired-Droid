package zone.thewired.droid.core.push

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.push.PushTestDoubles.FakeGateway
import zone.thewired.droid.core.push.PushTestDoubles.Harness
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PushRegistrarTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** Starts the registrar of [harness] and lets its first work run. */
    private fun TestScope.started(harness: Harness) {
        harness.registrar.start()
        runCurrent()
    }

    /** Turns push on with a gateway that [prepare] sets up, and returns what the gateway was asked. */
    private suspend fun enabledWith(
        test: TestScope,
        prepare: FakeGateway.() -> Unit,
    ): List<String> {
        val harness = Harness(test, diagnostics.log)
        harness.gateway.prepare()
        harness.registrar.enable()
        test.runCurrent()
        return harness.gateway.calls
    }

    @Test
    fun `enable without any distributor reports it and stays off`() =
        runTest {
            val harness = Harness(this, diagnostics.log)
            harness.registrar.enable()
            runCurrent()
            assertEquals(PushStatus.NoDistributor, harness.registrar.status.value)
            assertFalse(harness.settings.state.value.isPushEnabled)
            assertTrue(harness.gateway.calls.isEmpty())
        }

    @Test
    fun `enable picks the saved distributor first, then the default, then the first installed`() =
        runTest {
            val all =
                enabledWith(this) {
                    saved = "org.saved"
                    default = "org.default"
                    installed = listOf("org.first", "org.second")
                }
            assertEquals(listOf("use org.saved"), all)
            val noSaved =
                enabledWith(this) {
                    default = "org.default"
                    installed = listOf("org.first")
                }
            assertEquals(listOf("use org.default"), noSaved)
            val onlyInstalled = enabledWith(this) { installed = listOf("org.first", "org.second") }
            assertEquals(listOf("use org.first"), onlyInstalled)
        }

    @Test
    fun `once started and on, every account is registered, and new ones too`() =
        runTest {
            val harness = Harness(this, diagnostics.log)
            val one = harness.addAccount("1")
            val two = harness.addAccount("2")
            harness.gateway.installed = listOf("org.first")
            started(harness)
            harness.registrar.enable()
            runCurrent()
            assertEquals(PushStatus.On, harness.registrar.status.value)
            assertEquals(
                listOf("use org.first", "register ${one.key.storageKey}", "register ${two.key.storageKey}"),
                harness.gateway.calls,
            )
            harness.gateway.calls.clear()
            val three = harness.addAccount("3")
            runCurrent()
            assertEquals(listOf("register ${three.key.storageKey}"), harness.gateway.calls)
        }

    @Test
    fun `a removed account is unregistered`() =
        runTest {
            val harness = Harness(this, diagnostics.log, AppSettings(isPushEnabled = true))
            val one = harness.addAccount("1")
            val two = harness.addAccount("2")
            started(harness)
            harness.gateway.calls.clear()
            harness.accounts.list.value = listOf(one)
            runCurrent()
            assertEquals(listOf("unregister ${two.key.storageKey}"), harness.gateway.calls)
        }

    @Test
    fun `push that was on before a restart registers on start`() =
        runTest {
            val harness = Harness(this, diagnostics.log, AppSettings(isPushEnabled = true))
            val one = harness.addAccount("1")
            started(harness)
            assertEquals(PushStatus.On, harness.registrar.status.value)
            assertEquals(listOf("register ${one.key.storageKey}"), harness.gateway.calls)
        }

    @Test
    fun `disable unsubscribes each account and drops its registration`() =
        runTest {
            val harness = Harness(this, diagnostics.log)
            val one = harness.addAccount("1")
            val two = harness.addAccount("2")
            harness.gateway.installed = listOf("org.first")
            started(harness)
            harness.registrar.enable()
            runCurrent()
            harness.gateway.calls.clear()
            harness.registrar.disable()
            runCurrent()
            for (account in listOf(one, two)) {
                val session = harness.sessions.getValue(account.key)
                val pushCalls = session.push.calls
                assertTrue("unsubscribe" in pushCalls)
            }
            assertEquals(
                setOf("unregister ${one.key.storageKey}", "unregister ${two.key.storageKey}"),
                harness.gateway.calls.toSet(),
            )
            assertFalse(harness.settings.state.value.isPushEnabled)
            assertEquals(PushStatus.Off, harness.registrar.status.value)
        }

    @Test
    fun `disable still unregisters an account whose session is gone`() =
        runTest {
            val harness = Harness(this, diagnostics.log, AppSettings(isPushEnabled = true))
            val one = harness.addAccount("1")
            started(harness)
            harness.sessions.clear()
            harness.registrar.disable()
            runCurrent()
            assertEquals(
                listOf("register ${one.key.storageKey}", "unregister ${one.key.storageKey}"),
                harness.gateway.calls,
            )
        }

    @Test
    fun `start forgets accounts removed before a restart`() =
        runTest {
            val harness = Harness(this, diagnostics.log, AppSettings(isPushEnabled = true))
            harness.registrations.keys = setOf("gone-key")
            val one = harness.addAccount("1")
            started(harness)
            assertEquals(
                listOf("register ${one.key.storageKey}", "unregister gone-key"),
                harness.gateway.calls,
            )
            assertEquals(setOf(one.key.storageKey), harness.registrations.keys)
        }

    @Test
    fun `registrations are saved as they change`() =
        runTest {
            val harness = Harness(this, diagnostics.log, AppSettings(isPushEnabled = true))
            val one = harness.addAccount("1")
            val two = harness.addAccount("2")
            started(harness)
            assertEquals(setOf(one.key.storageKey, two.key.storageKey), harness.registrations.keys)
            harness.accounts.list.value = listOf(one)
            runCurrent()
            assertEquals(setOf(one.key.storageKey), harness.registrations.keys)
            val saves = harness.registrations.saves
            // A new emission with the same accounts: only a name changed.
            harness.accounts.list.value = listOf(one.copy(displayName = "Renamed"))
            runCurrent()
            assertEquals(saves, harness.registrations.saves)
        }

    @Test
    fun `disable before the first pass uses the saved set`() =
        runTest {
            val harness = Harness(this, diagnostics.log)
            val one = harness.addAccount("1")
            harness.registrations.keys = setOf(one.key.storageKey)
            harness.registrar.disable()
            runCurrent()
            val session = harness.sessions.getValue(one.key)
            val pushCalls = session.push.calls
            assertTrue("unsubscribe" in pushCalls)
            assertEquals(listOf("unregister ${one.key.storageKey}"), harness.gateway.calls)
            assertTrue(harness.registrations.keys.isEmpty())
        }

    @Test
    fun `start runs only once`() =
        runTest {
            val harness = Harness(this, diagnostics.log, AppSettings(isPushEnabled = true))
            val one = harness.addAccount("1")
            assertFalse(harness.registrar.isStarted)
            started(harness)
            started(harness)
            assertTrue(harness.registrar.isStarted)
            assertEquals(listOf("register ${one.key.storageKey}"), harness.gateway.calls)
        }

    @Test
    fun `a failure shows in the status`() =
        runTest {
            val harness = Harness(this, diagnostics.log)
            harness.registrar.markFailed("NETWORK")
            assertEquals(PushStatus.Failed("NETWORK"), harness.registrar.status.value)
        }

    @Test
    fun `the module hands out the registrar as the switch`() =
        runTest {
            val harness = Harness(this, diagnostics.log)
            assertSame(harness.registrar, PushModule.pushSwitch(harness.registrar))
        }
}
