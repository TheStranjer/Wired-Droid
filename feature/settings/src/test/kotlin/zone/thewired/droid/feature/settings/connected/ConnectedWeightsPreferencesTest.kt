package zone.thewired.droid.feature.settings.connected

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.ModelSharing
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.settings.connected.ConnectedDoubles.MemoryModels
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How the Connected weights screen reads and changes the Connected preferences. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectedWeightsPreferencesTest {
    /** Prints the breadcrumbs of a failing test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The dispatcher everything runs on. */
    private val dispatcher = StandardTestDispatcher()

    /** The account whose preferences are shown. */
    private val key = SampleData.accountKey()

    /** The account's session. */
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.ConnectedTimeline)))

    /** What the server has before a test changes it. */
    private val kept = ConnectedPreferences(ConnectedConsent.Learning, true, listOf("en"))

    /** Every change the server was asked to save. */
    private val saved = mutableListOf<ConnectedPreferencesChange>()

    /** The sharing choices on the phone. */
    private val models = MemoryModels()

    /** Puts the test dispatcher in the main one's place and sets the server's answers. */
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.discovery.connectedWeights = { Outcome.Success(ConnectedWeights()) }
        session.discovery.connectedPreferences = { Outcome.Success(kept) }
        session.discovery.saveConnectedPreferences = { change ->
            saved += change
            Outcome.Success(
                kept.copy(
                    consent = change.consent ?: kept.consent,
                    isLanguageFilterOn = change.isLanguageFilterOn ?: kept.isLanguageFilterOn,
                    languages = change.languages ?: kept.languages,
                ),
            )
        }
    }

    /** Gives the main dispatcher back. */
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model of the account whose key is [account], over the session [current]. */
    private fun newViewModel(
        account: String = key.storageKey,
        current: FakeAccountSession = session,
    ): ConnectedWeightsViewModel {
        val sessions = SessionProvider { current }
        return ConnectedWeightsViewModel(
            account = account,
            sessions = sessions,
            connected = ConnectedPreferencesRepository(sessions = sessions, log = diagnostics.log),
            sharing = ModelSharing(sessions, models, diagnostics.log),
            log = diagnostics.log,
        )
    }

    @Test
    fun `loads the reader's Connected preferences with the weights`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(kept, viewModel.state.value.preferences)
        }

    @Test
    fun `choosing a consent saves it`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.setConsent(ConnectedConsent.Off)
            runCurrent()
            assertContains(session.discovery.calls, "saveConnectedPreferences")
            assertEquals(listOf(ConnectedPreferencesChange(consent = ConnectedConsent.Off)), saved)
            assertEquals(
                ConnectedConsent.Off,
                viewModel.state.value.preferences
                    ?.consent,
            )
        }

    @Test
    fun `switching the language filter saves only the switch`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.setLanguageFilter(false)
            runCurrent()
            assertEquals(listOf(ConnectedPreferencesChange(isLanguageFilterOn = false)), saved)
            assertEquals(kept.copy(isLanguageFilterOn = false), viewModel.state.value.preferences)
        }

    @Test
    fun `setting the languages saves only the languages`() =
        runTest(dispatcher) {
            val codes = Locale.getISOLanguages().take(25)
            val viewModel = newViewModel()
            runCurrent()
            viewModel.setLanguages(codes)
            runCurrent()
            assertEquals(listOf(ConnectedPreferencesChange(languages = codes.take(20))), saved)
            assertEquals(kept.copy(languages = codes.take(20)), viewModel.state.value.preferences)
        }

    @Test
    fun `a failed save shows why and keeps what the server had`() =
        runTest(dispatcher) {
            session.discovery.saveConnectedPreferences = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.setConsent(ConnectedConsent.Off)
            runCurrent()
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertEquals(kept, viewModel.state.value.preferences)
        }

    @Test
    fun `a failed preferences load only leaves the section out`() =
        runTest(dispatcher) {
            session.discovery.connectedPreferences = { Outcome.Failure(SessionError.Network("offline")) }
            val viewModel = newViewModel()
            runCurrent()
            assertNull(viewModel.state.value.preferences)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `shows whether the model is already shared`() =
        runTest(dispatcher) {
            models.shared += key
            val viewModel = newViewModel()
            runCurrent()
            assertTrue(viewModel.state.value.isModelShared)
        }

    @Test
    fun `switching sharing keeps the choice`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.setModelShared(true)
            runCurrent()
            assertTrue(viewModel.state.value.isModelShared)
            assertEquals(setOf(key), models.shared)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `a copy the server will not delete shows why`() =
        runTest(dispatcher) {
            val sharing = FakeAccountSession(key, Capabilities(setOf(Capability.SettingsStore)))
            sharing.discovery.connectedWeights = { Outcome.Success(ConnectedWeights()) }
            sharing.settingsStore.write = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            models.shared += key
            val viewModel = newViewModel(current = sharing)
            runCurrent()
            viewModel.setModelShared(false)
            runCurrent()
            assertFalse(viewModel.state.value.isModelShared)
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
        }

    @Test
    fun `an account key that does not parse does nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "nonsense")
            runCurrent()
            viewModel.setConsent(ConnectedConsent.Off)
            viewModel.setLanguageFilter(false)
            viewModel.setModelShared(true)
            viewModel.setLanguages(listOf("en"))
            runCurrent()
            assertEquals(emptyList<ConnectedPreferencesChange>(), saved)
            assertEquals(emptySet(), models.shared.toSet())
            assertNull(viewModel.state.value.preferences)
        }
}
