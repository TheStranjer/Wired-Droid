package zone.thewired.droid.feature.admin.config

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tests what the config view model loads, drafts and changes. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConfigViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The config as the server first answers it. */
    private val loaded = ConfigSamples.snapshot(Field.entries)

    /** A draft of the name that differs from the server's value. */
    private val renamed = ConfigValue.Text("new")

    /** Points the main dispatcher at the test one and serves a config with one description. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.config.config = { Outcome.Success(loaded) }
        session.admin.config.descriptions = { Outcome.Success(mapOf(Field.Name to "Name of the instance")) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the test account. */
    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
    ) = ConfigViewModel(account = key.storageKey, sessions = sessions, log = log)

    /** A view model that has finished its first load. */
    private fun TestScope.loadedViewModel(log: LogSink = diagnostics.log): ConfigViewModel {
        val viewModel = newViewModel(log = log)
        runCurrent()
        return viewModel
    }

    @Test
    fun `loads the config and then its descriptions`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            assertEquals(loaded, viewModel.state.value.snapshot)
            assertFalse(viewModel.state.value.isLoading)
            assertEquals("Name of the instance", viewModel.state.value.descriptions[Field.Name])
            assertEquals(listOf("config", "descriptions"), session.admin.config.calls)
        }

    @Test
    fun `a reload keeps the drafts and the descriptions`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.edit(Field.Name, renamed)
            viewModel.reload()
            runCurrent()
            assertEquals(renamed, viewModel.state.value.valueOf(Field.Name))
            assertEquals(listOf("config", "descriptions", "config"), session.admin.config.calls)
        }

    @Test
    fun `failed descriptions leave no error`() =
        runTest(dispatcher) {
            session.admin.config.descriptions = { Outcome.Failure(SessionError.Server(500, "")) }
            val viewModel = loadedViewModel()
            assertNull(viewModel.state.value.error)
            assertTrue(
                viewModel.state.value.descriptions
                    .isEmpty(),
            )
        }

    @Test
    fun `a failed load keeps the error and a retry loads again`() =
        runTest(dispatcher) {
            session.admin.config.config = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
            assertNull(viewModel.state.value.snapshot)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.config.config = { Outcome.Success(loaded) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals(loaded, viewModel.state.value.snapshot)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `a file-kept config reports unsupported`() =
        runTest(dispatcher) {
            val unsupported = SessionError.Unsupported(Capability.AdminConfig)
            session.admin.config.config = { Outcome.Failure(unsupported) }
            val viewModel = loadedViewModel()
            assertEquals(unsupported, viewModel.state.value.error)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertNull(viewModel.state.value.valueOf(Field.Name))
            assertTrue(
                session.admin.config.calls
                    .isEmpty(),
            )
        }

    @Test
    fun `an edit is a draft and the server's own value drops it`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.edit(Field.Name, renamed)
            assertEquals(renamed, viewModel.state.value.valueOf(Field.Name))
            assertTrue(viewModel.state.value.isChanged(Field.Name))
            viewModel.edit(Field.Name, ConfigValue.Text("example"))
            assertFalse(viewModel.state.value.isChanged(Field.Name))
            assertEquals(ConfigValue.Text("example"), viewModel.state.value.valueOf(Field.Name))
        }

    @Test
    fun `discard forgets every draft`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.edit(Field.Name, renamed)
            viewModel.edit(Field.Open, ConfigValue.Flag(false))
            viewModel.discard()
            assertTrue(
                viewModel.state.value.drafts
                    .isEmpty(),
            )
        }

    @Test
    fun `apply saves the drafts and shows the server's answer`() =
        runTest(dispatcher) {
            val answer = loaded.copy(isRebootNeeded = true)
            val sent = mutableMapOf<ConfigField, ConfigValue>()
            session.admin.config.save = { values ->
                sent.putAll(values)
                Outcome.Success(answer)
            }
            val viewModel = loadedViewModel()
            viewModel.edit(Field.Name, renamed)
            viewModel.edit(Field.Open, ConfigValue.Flag(false))
            viewModel.apply()
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            val expected = mapOf<ConfigField, ConfigValue>(Field.Name to renamed, Field.Open to ConfigValue.Flag(false))
            assertEquals(expected, sent)
            assertTrue(
                viewModel.state.value.drafts
                    .isEmpty(),
            )
            assertEquals(answer, viewModel.state.value.snapshot)
            assertFalse(viewModel.state.value.isBusy)
            assertEquals(
                "save Name,Open",
                session.admin.config.calls
                    .last(),
            )
        }

    @Test
    fun `a refused apply keeps the drafts and the error`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(422, "limit too high")
            session.admin.config.save = { Outcome.Failure(refusal) }
            val viewModel = loadedViewModel()
            viewModel.edit(Field.Name, renamed)
            viewModel.apply()
            runCurrent()
            assertEquals(renamed, viewModel.state.value.valueOf(Field.Name))
            assertEquals(refusal, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `apply without drafts does nothing`() =
        runTest(dispatcher) {
            val viewModel = loadedViewModel()
            viewModel.apply()
            assertFalse(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(listOf("config", "descriptions"), session.admin.config.calls)
        }

    @Test
    fun `reset drops the stored value and its draft`() =
        runTest(dispatcher) {
            session.admin.config.reset = { Outcome.Success(loaded) }
            val viewModel = loadedViewModel()
            viewModel.edit(Field.Name, renamed)
            viewModel.edit(Field.Open, ConfigValue.Flag(false))
            viewModel.reset(Field.Name)
            runCurrent()
            assertFalse(viewModel.state.value.isChanged(Field.Name))
            assertTrue(viewModel.state.value.isChanged(Field.Open))
            assertEquals(
                "reset Name",
                session.admin.config.calls
                    .last(),
            )
        }

    @Test
    fun `restart clears the reboot banner`() =
        runTest(dispatcher) {
            session.admin.config.config = { Outcome.Success(loaded.copy(isRebootNeeded = true)) }
            session.admin.config.restart = { Outcome.Success(Unit) }
            val viewModel = loadedViewModel()
            viewModel.restart()
            runCurrent()
            assertEquals(loaded, viewModel.state.value.snapshot)
            assertEquals(
                "restart",
                session.admin.config.calls
                    .last(),
            )
        }

    @Test
    fun `a failed restart keeps it`() =
        runTest(dispatcher) {
            val pending = loaded.copy(isRebootNeeded = true)
            session.admin.config.config = { Outcome.Success(pending) }
            session.admin.config.restart = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loadedViewModel()
            viewModel.restart()
            runCurrent()
            assertEquals(pending, viewModel.state.value.snapshot)
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
        }

    @Test
    fun `changes are ignored while one is on its way`() =
        runTest(dispatcher) {
            session.admin.config.save = { Outcome.Success(loaded) }
            val viewModel = loadedViewModel()
            viewModel.edit(Field.Name, renamed)
            viewModel.apply()
            viewModel.reset(Field.Name)
            viewModel.restart()
            viewModel.edit(Field.Name, ConfigValue.Text("other"))
            assertEquals(renamed, viewModel.state.value.valueOf(Field.Name))
            runCurrent()
            assertEquals(listOf("config", "descriptions", "save Name"), session.admin.config.calls)
        }

    @Test
    fun `dismissing forgets the error`() =
        runTest(dispatcher) {
            session.admin.config.config = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = loadedViewModel()
            viewModel.dismissError()
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `leaves breadcrumbs without any value`() =
        runTest(dispatcher) {
            session.admin.config.save = { Outcome.Success(loaded) }
            val lines = mutableListOf<String>()
            val viewModel = loadedViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.edit(Field.Name, ConfigValue.Text("hunter2"))
            viewModel.apply()
            runCurrent()
            assertEquals(
                listOf(
                    "config load requested",
                    "config arrived: 2 fields, needs reboot false",
                    "descriptions requested",
                    "descriptions arrived: 1",
                    "edit Name",
                    "apply 1 fields requested",
                    "apply 1 fields done",
                ),
                lines,
            )
        }

    /** The config fields these tests use. */
    private enum class Field(
        override val kind: ConfigKind,
    ) : ConfigField {
        /** A line of text. */
        Name(ConfigKind.Text),

        /** A switch. */
        Open(ConfigKind.Flag),
    }
}
