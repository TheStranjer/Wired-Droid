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
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelRefreshTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val profile = ProfileFixtures.profile()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.profiles.profile = { Outcome.Success(profile) }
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

    private fun loaded(
        relationship: Relationship = ProfileFixtures.relationship(),
        isFollowBusy: Boolean = false,
    ) = ProfileHeaderState.Loaded(
        profile = profile,
        relationship = relationship,
        isSelf = false,
        isFollowBusy = isFollowBusy,
    )

    /** How often the profile of the account was asked for. */
    private fun profileCalls(): Int = session.profiles.calls.count { it == "profile 7" }

    @Test
    fun `refreshing keeps the profile and then shows the new copy`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            val answer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { answer.await() }
            viewModel.refresh()
            assertEquals(loaded().copy(isRefreshing = true), viewModel.header.value)
            runCurrent()
            viewModel.refresh()
            val newer = ProfileFixtures.profile(author = ProfileFixtures.author(displayName = "Eiri"))
            answer.complete(Outcome.Success(newer))
            runCurrent()
            assertEquals(loaded().copy(profile = newer), viewModel.header.value)
            assertEquals(2, profileCalls())
        }

    @Test
    fun `a failed refresh keeps the profile and says why`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val events = mutableListOf<PostNavigationEvent>()
            backgroundScope.launch { viewModel.events.collect { events += it } }
            runCurrent()
            val error = SessionError.Network(detail = "down")
            session.profiles.profile = { Outcome.Failure(error) }
            viewModel.refresh()
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(error)), events)
            assertTrue(lines.any { it.startsWith("profile refresh failed:") })
        }

    @Test
    fun `a failed refresh keeps a follow made while it ran`() =
        runTest(dispatcher) {
            val following = ProfileFixtures.relationship(isFollowing = true)
            session.profiles.setFollowing = { _, _ -> Outcome.Success(following) }
            val viewModel = newViewModel()
            runCurrent()
            val answer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { answer.await() }
            viewModel.refresh()
            viewModel.toggleFollow()
            runCurrent()
            answer.complete(Outcome.Failure(SessionError.NotFound))
            runCurrent()
            assertEquals(loaded(relationship = following), viewModel.header.value)
        }

    @Test
    fun `a refresh that fails after a reload leaves the reload loading`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            val refreshAnswer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { refreshAnswer.await() }
            viewModel.refresh()
            runCurrent()
            val reloadAnswer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { reloadAnswer.await() }
            viewModel.reload()
            runCurrent()
            refreshAnswer.complete(Outcome.Failure(SessionError.NotFound))
            runCurrent()
            assertEquals(ProfileHeaderState.Loading, viewModel.header.value)
            reloadAnswer.complete(Outcome.Success(profile))
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
        }

    @Test
    fun `a newer reload wins over an older one`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val olderAnswer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { olderAnswer.await() }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            runCurrent()
            val newerAnswer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { newerAnswer.await() }
            viewModel.reload()
            runCurrent()
            val newer = ProfileFixtures.profile(author = ProfileFixtures.author(displayName = "new"))
            newerAnswer.complete(Outcome.Success(newer))
            runCurrent()
            val older = ProfileFixtures.profile(author = ProfileFixtures.author(displayName = "old"))
            olderAnswer.complete(Outcome.Success(older))
            runCurrent()
            assertEquals(loaded().copy(profile = newer), viewModel.header.value)
            assertTrue("older profile fetch cancelled" in lines)
        }

    @Test
    fun `keeps a follow result that arrives while the profile reloads`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val followAnswer = CompletableDeferred<Outcome<Relationship>>()
            session.profiles.setFollowing = { _, _ -> followAnswer.await() }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            runCurrent()
            viewModel.toggleFollow()
            runCurrent()
            val profileAnswer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { profileAnswer.await() }
            viewModel.reload()
            runCurrent()
            val following = ProfileFixtures.relationship(isFollowing = true)
            followAnswer.complete(Outcome.Success(following))
            runCurrent()
            profileAnswer.complete(Outcome.Success(profile))
            runCurrent()
            assertEquals(loaded(relationship = following), viewModel.header.value)
            assertTrue("follow result kept until the profile loads" in lines)
        }

    @Test
    fun `a failed follow during a reload keeps the server's relationship`() =
        runTest(dispatcher) {
            val followAnswer = CompletableDeferred<Outcome<Relationship>>()
            session.profiles.setFollowing = { _, _ -> followAnswer.await() }
            val viewModel = newViewModel()
            val events = mutableListOf<PostNavigationEvent>()
            backgroundScope.launch { viewModel.events.collect { events += it } }
            runCurrent()
            viewModel.toggleFollow()
            runCurrent()
            val profileAnswer = CompletableDeferred<Outcome<Profile>>()
            session.profiles.profile = { profileAnswer.await() }
            val fromServer = ProfileFixtures.relationship(isFollowedBy = true)
            session.profiles.relationship = { Outcome.Success(fromServer) }
            viewModel.reload()
            runCurrent()
            followAnswer.complete(Outcome.Failure(SessionError.NotFound))
            runCurrent()
            profileAnswer.complete(Outcome.Success(profile))
            runCurrent()
            assertEquals(loaded(relationship = fromServer), viewModel.header.value)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), events)
        }

    @Test
    fun `refreshing a failed profile loads it again`() =
        runTest(dispatcher) {
            session.profiles.profile = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            session.profiles.profile = { Outcome.Success(profile) }
            viewModel.refresh()
            assertEquals(ProfileHeaderState.Loading, viewModel.header.value)
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
        }

    @Test
    fun `refreshing while the profile loads does nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.refresh()
            runCurrent()
            assertEquals(loaded(), viewModel.header.value)
            assertEquals(1, profileCalls())
        }

    @Test
    fun `refreshing while a follow is busy does nothing`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Relationship>>()
            session.profiles.setFollowing = { _, _ -> answer.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.toggleFollow()
            runCurrent()
            viewModel.refresh()
            runCurrent()
            assertEquals(loaded(isFollowBusy = true), viewModel.header.value)
            assertEquals(1, profileCalls())
        }
}
