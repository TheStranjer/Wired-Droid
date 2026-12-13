package zone.thewired.droid.feature.admin.frontends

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

/** Tests what the frontends view model loads, installs and makes the default. */
@OptIn(ExperimentalCoroutinesApi::class)
class FrontendsViewModelTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher that stands in for the main one. */
    private val dispatcher = StandardTestDispatcher()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** What the server answers an install of admin-fe with. */
    private val installed = listOf(FrontendsFixtures.pleroma, AdminSamples.frontend(name = "admin-fe"))

    /** Points the main dispatcher at the test one and serves two frontends. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.admin.frontends.frontends = { Outcome.Success(FrontendsFixtures.frontends) }
        session.admin.frontends.install = { _, _ -> Outcome.Success(installed) }
        session.admin.frontends.makePrimary = { _, _ -> Outcome.Success(Unit) }
    }

    /** Puts the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the test account. */
    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        FrontendsViewModel(account = key.storageKey, sessions = sessions, log = diagnostics.log)

    /** A view model of the test account that has finished its first load. */
    private fun TestScope.loaded(): FrontendsViewModel {
        val viewModel = newViewModel()
        runCurrent()
        return viewModel
    }

    /** The calls made after the first load. */
    private fun changes(): List<String> =
        session.admin.frontends.calls
            .drop(1)

    @Test
    fun `loads the frontends`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            assertEquals(FrontendsFixtures.frontends, viewModel.state.value.frontends)
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(listOf("frontends"), session.admin.frontends.calls)
        }

    @Test
    fun `a failed load keeps the error and a reload tries again`() =
        runTest(dispatcher) {
            session.admin.frontends.frontends = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = loaded()
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
            session.admin.frontends.frontends = { Outcome.Success(FrontendsFixtures.frontends) }
            viewModel.reload()
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertNull(viewModel.state.value.error)
            assertEquals(FrontendsFixtures.frontends, viewModel.state.value.frontends)
        }

    @Test
    fun `installs a frontend at its default version`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.install(FrontendsFixtures.adminFe)
            assertTrue(viewModel.state.value.isBusy)
            runCurrent()
            assertEquals(listOf("install admin-fe stable"), changes())
            assertEquals(installed, viewModel.state.value.frontends)
            assertEquals(FrontendNotice.Installed("admin-fe"), viewModel.state.value.notice)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `installs a frontend with no version as the server's default`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.install(FrontendsFixtures.adminFe.copy(ref = null))
            runCurrent()
            assertEquals(listOf("install admin-fe default"), changes())
        }

    @Test
    fun `a failed install shows the server's reason`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(400, "Could not download")
            session.admin.frontends.install = { _, _ -> Outcome.Failure(refusal) }
            val viewModel = loaded()
            viewModel.install(FrontendsFixtures.adminFe)
            runCurrent()
            assertEquals(refusal, viewModel.state.value.error)
            assertNull(viewModel.state.value.notice)
            assertFalse(viewModel.state.value.isBusy)
            assertEquals(FrontendsFixtures.frontends, viewModel.state.value.frontends)
        }

    @Test
    fun `makes an installed frontend the default`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.makeDefault(FrontendsFixtures.pleroma)
            runCurrent()
            assertEquals(listOf("makePrimary pleroma-fe stable"), changes())
            assertEquals(FrontendNotice.MadeDefault("pleroma-fe"), viewModel.state.value.notice)
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `a frontend with no version cannot be made the default`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.makeDefault(AdminSamples.frontend(isInstalled = false).copy(ref = null))
            runCurrent()
            assertTrue(changes().isEmpty())
            assertFalse(viewModel.state.value.isBusy)
        }

    @Test
    fun `changes wait for each other`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.install(FrontendsFixtures.adminFe)
            viewModel.install(FrontendsFixtures.pleroma)
            runCurrent()
            assertEquals(listOf("install admin-fe stable"), changes())
        }

    @Test
    fun `dismissing clears the notice and the error`() =
        runTest(dispatcher) {
            val viewModel = loaded()
            viewModel.install(FrontendsFixtures.adminFe)
            runCurrent()
            session.admin.frontends.frontends = { Outcome.Failure(SessionError.Forbidden) }
            viewModel.reload()
            runCurrent()
            viewModel.dismiss()
            assertNull(viewModel.state.value.notice)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertTrue(
                session.admin.frontends.calls
                    .isEmpty(),
            )
        }
}
