package zone.thewired.droid.feature.admin.stats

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
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.AdminSamples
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

/** Tests what the stats view model asks for and keeps. */
@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** Points the main dispatcher at the test one and serves the sample numbers. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.stats.stats = { _, _ -> Outcome.Success(AdminSamples.stats()) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the test account that has finished its first load. */
    private fun TestScope.loaded(sessions: SessionProvider = SessionProvider { session }): StatsViewModel {
        val viewModel =
            StatsViewModel(
                account = key.storageKey,
                sessions = sessions,
                clock = StatsFixtures.clock,
                log = diagnostics.log,
            )
        runCurrent()
        return viewModel
    }

    @Test
    fun `asks for the last thirty days`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf("stats 2026-11-12T12:00:00Z 2026-12-12T12:00:00Z"), session.admin.stats.calls)
        }

    @Test
    fun `shows the server's numbers`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            assertEquals(AdminSamples.stats(), viewModel.state.value.stats)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `a failed load keeps the error and a refresh tries again`() =
        runTest(dispatcher) {
            session.admin.stats.stats = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loaded()
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.stats.stats = { _, _ -> Outcome.Success(AdminSamples.stats()) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertNull(viewModel.state.value.error)
            assertEquals(AdminSamples.stats(), viewModel.state.value.stats)
            assertEquals(2, session.admin.stats.calls.size)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = loaded(sessions = SessionProvider { null })
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.stats.calls
                    .isEmpty(),
            )
        }
}
