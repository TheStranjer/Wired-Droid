package zone.thewired.droid.feature.profile

import kotlinx.coroutines.CompletableDeferred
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
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Muting and blocking the account of a profile. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelModerationTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val plain = ProfileFixtures.relationship()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile()) }
        session.profiles.relationship = { Outcome.Success(plain) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(log: LogSink = diagnostics.log): ProfileViewModel {
        val sessions = SessionProvider { session }
        return ProfileViewModel(
            account = key.storageKey,
            accountId = "7",
            sessions = sessions,
            store = PostStore(sessions = sessions, scope = backgroundScope, log = log),
            log = log,
        )
    }

    private fun ProfileViewModel.loaded() = header.value as ProfileHeaderState.Loaded

    /** Runs [toggle] on a profile that stands as [before], with a server that answers [after]. */
    private fun TestScope.change(
        before: Relationship,
        after: Relationship,
        toggle: ProfileViewModel.() -> Unit,
    ) {
        session.profiles.relationship = { Outcome.Success(before) }
        session.profiles.setMuting = { _, _ -> Outcome.Success(after) }
        session.profiles.setBlocking = { _, _ -> Outcome.Success(after) }
        val viewModel = newViewModel()
        runCurrent()
        viewModel.toggle()
        assertTrue(viewModel.loaded().isFollowBusy)
        runCurrent()
        assertEquals(after, viewModel.loaded().relationship)
        assertFalse(viewModel.loaded().isFollowBusy)
    }

    @Test
    fun `mutes an account that is not muted`() =
        runTest(dispatcher) {
            change(before = plain, after = plain.copy(isMuting = true)) { toggleMute() }
            assertEquals("setMuting 7 true", session.profiles.calls.last())
        }

    @Test
    fun `unmutes a muted account`() =
        runTest(dispatcher) {
            change(before = plain.copy(isMuting = true), after = plain) { toggleMute() }
            assertEquals("setMuting 7 false", session.profiles.calls.last())
        }

    @Test
    fun `blocks an account`() =
        runTest(dispatcher) {
            change(before = plain, after = plain.copy(isBlocking = true)) { toggleBlock() }
            assertEquals("setBlocking 7 true", session.profiles.calls.last())
        }

    @Test
    fun `unblocks a blocked account`() =
        runTest(dispatcher) {
            change(before = plain.copy(isBlocking = true), after = plain) { toggleBlock() }
            assertEquals("setBlocking 7 false", session.profiles.calls.last())
        }

    @Test
    fun `keeps the old relationship and reports a failed mute`() =
        runTest(dispatcher) {
            session.profiles.setMuting = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = { _, _, message -> lines += message })
            val events = mutableListOf<PostNavigationEvent>()
            backgroundScope.launch { viewModel.events.collect { events += it } }
            runCurrent()
            viewModel.toggleMute()
            runCurrent()
            assertEquals(plain, viewModel.loaded().relationship)
            assertFalse(viewModel.loaded().isFollowBusy)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), events)
            assertTrue("mute change requested" in lines)
            assertTrue("mute change failed: NotFound" in lines)
        }

    @Test
    fun `ignores a mute while another change is busy`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Relationship>>()
            session.profiles.setFollowing = { _, _ -> answer.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.toggleFollow()
            runCurrent()
            viewModel.toggleMute()
            runCurrent()
            assertFalse(session.profiles.calls.any { it.startsWith("setMuting") })
            answer.complete(Outcome.Success(plain))
            runCurrent()
        }
}
