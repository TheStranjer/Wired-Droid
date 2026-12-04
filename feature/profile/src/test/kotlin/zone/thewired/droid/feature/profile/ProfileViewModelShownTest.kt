package zone.thewired.droid.feature.profile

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
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    private fun TestScope.newViewModel(log: LogSink = diagnostics.log) =
        ProfileViewModel(
            account = key.storageKey,
            accountId = "7",
            sessions = SessionProvider { session },
            store = PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = log),
            log = log,
        )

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
    fun `loads the profile again when it comes back from another screen`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            runCurrent()
            viewModel.onShown()
            viewModel.onHidden(isChangingConfigurations = false)
            viewModel.onShown()
            assertEquals(ProfileHeaderState.Loading, viewModel.header.value)
            runCurrent()
            assertEquals(listOf("profile 7", "relationship 7", "profile 7", "relationship 7"), session.profiles.calls)
            assertTrue("screen shown (back from another screen: true)" in lines)
        }

    @Test
    fun `does not load the profile again after a rotation`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onShown()
            viewModel.onHidden(isChangingConfigurations = true)
            viewModel.onShown()
            runCurrent()
            assertEquals(listOf("profile 7", "relationship 7"), session.profiles.calls)
        }

    @Test
    fun `loads again only once per return`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onHidden(isChangingConfigurations = false)
            viewModel.onShown()
            runCurrent()
            viewModel.onShown()
            runCurrent()
            assertEquals(listOf("profile 7", "relationship 7", "profile 7", "relationship 7"), session.profiles.calls)
        }
}
