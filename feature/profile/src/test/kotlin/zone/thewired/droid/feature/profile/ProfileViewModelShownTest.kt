package zone.thewired.droid.feature.profile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelShownTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile()) }
        session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(accountId = it)) }
        session.profiles.posts = { _, _ -> Outcome.Success(Page(emptyList(), null, null)) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(accountId: String = "7") =
        ProfileViewModel(
            account = key.storageKey,
            accountId = accountId,
            sessions = SessionProvider { session },
            log = diagnostics.log,
        )

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ProfileViewModel): List<ProfileEvent> {
        val events = mutableListOf<ProfileEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    @Test
    fun `asks the screen to open the editor`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(accountId = key.userId)
            val events = collectEvents(viewModel)
            viewModel.onEditProfile()
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.EditProfile), events)
        }

    @Test
    fun `does not load the profile again when it is shown the first time`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onShown()
            runCurrent()
            assertEquals(listOf("profile 7", "relationship 7"), session.profiles.calls)
        }

    @Test
    fun `loads the profile again when it is shown again`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onShown()
            viewModel.onShown()
            assertEquals(ProfileHeaderState.Loading, viewModel.header.value)
            runCurrent()
            assertEquals(listOf("profile 7", "relationship 7", "profile 7", "relationship 7"), session.profiles.calls)
        }
}
