package zone.thewired.droid.feature.settings

import kotlinx.coroutines.CompletableDeferred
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
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostingDefaults
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeAccountRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeDefaultTimelines
import zone.thewired.droid.feature.settings.SettingsTestDoubles.account
import zone.thewired.droid.feature.settings.SettingsTestDoubles.signOuts
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AccountsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val first = account("1")
    private val second = account("2")
    private val accounts = FakeAccountRepository(listOf(first, second))
    private var firstSession = session(first.key, Visibility.Unlisted)
    private val secondSession = session(second.key, Visibility.FollowersOnly)
    private var isSignedOut = false
    private val timelines = FakeDefaultTimelines()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * A session of the account [key] on a server with [features], whose posting defaults are [visibility], with
     * sensitive media.
     */
    private fun session(
        key: AccountKey,
        visibility: Visibility?,
        features: Set<Capability> = emptySet(),
    ): FakeAccountSession {
        val session = FakeAccountSession(account = key, capabilities = Capabilities(features))
        session.profiles.editableProfile = { profile(visibility) }
        session.profiles.updatePostingDefaults = { Outcome.Success(Unit) }
        return session
    }

    /** The answer of a profile whose default visibility is [visibility] and whose media is sensitive. */
    private fun profile(visibility: Visibility?): Outcome<EditableProfile> =
        Outcome.Success(
            EditableProfile(
                displayName = "a",
                note = "",
                fields = emptyList(),
                defaultVisibility = visibility,
                isSensitiveByDefault = true,
            ),
        )

    private fun newViewModel(
        repository: FakeAccountRepository = accounts,
        scope: TestScope,
    ): AccountsViewModel =
        AccountsViewModel(
            accounts = repository,
            signOuts = signOuts(accounts = repository, scope = scope.backgroundScope, log = diagnostics.log),
            sessions =
                SessionProvider { key ->
                    if (isSignedOut) null else listOf(firstSession, secondSession).first { it.account == key }
                },
            timelines = timelines,
            log = diagnostics.log,
        )

    private fun TestScope.viewModel(repository: FakeAccountRepository = accounts): AccountsViewModel {
        val viewModel = newViewModel(repository = repository, scope = this)
        runCurrent()
        return viewModel
    }

    private fun breadcrumbs(): List<String> = diagnostics.log.entries.map { it.message }

    private fun saves(): List<String> = firstSession.profiles.calls.filter { it.startsWith("posting defaults") }

    @Test
    fun `lists the accounts and the active one`() =
        runTest(dispatcher) {
            val state = viewModel().state.value
            assertEquals(listOf(first, second), state.accounts)
            assertEquals(first.key, state.activeKey)
        }

    @Test
    fun `switches the active account`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.switchTo(second.key)
            runCurrent()
            assertEquals(second.key, viewModel.state.value.activeKey)
            assertTrue("switch requested: https://example.social" in breadcrumbs())
        }

    @Test
    fun `signs an account out`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.signOut(second.key)
            runCurrent()
            assertEquals(listOf(first), viewModel.state.value.accounts)
            assertTrue("sign out requested: https://example.social" in breadcrumbs())
        }

    @Test
    fun `loads the active account's posting defaults`() =
        runTest(dispatcher) {
            val state = viewModel().state.value
            assertEquals(PostingDefaults(Visibility.Unlisted, true), state.postingDefaults)
            assertFalse(state.isLoadingDefaults)
            assertTrue("defaults requested: https://example.social" in breadcrumbs())
            assertTrue("defaults arrived: Unlisted, sensitive true" in breadcrumbs())
        }

    @Test
    fun `says while the defaults are loading`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<EditableProfile>>()
            firstSession.profiles.editableProfile = { answer.await() }
            val viewModel = viewModel()
            assertTrue(viewModel.state.value.isLoadingDefaults)
            answer.complete(profile(Visibility.Public))
            runCurrent()
            assertFalse(viewModel.state.value.isLoadingDefaults)
        }

    @Test
    fun `a server that does not say leaves the defaults unknown`() =
        runTest(dispatcher) {
            firstSession.profiles.editableProfile = { profile(null) }
            assertNull(viewModel().state.value.postingDefaults)
            assertTrue("defaults unavailable: not said" in breadcrumbs())
        }

    @Test
    fun `a failed read leaves the defaults unknown`() =
        runTest(dispatcher) {
            firstSession.profiles.editableProfile = { Outcome.Failure(SessionError.NotFound) }
            val state = viewModel().state.value
            assertNull(state.postingDefaults)
            assertFalse(state.isLoadingDefaults)
            assertTrue("defaults unavailable: NotFound" in breadcrumbs())
        }

    @Test
    fun `an account without a session has unknown defaults`() =
        runTest(dispatcher) {
            isSignedOut = true
            assertNull(viewModel().state.value.postingDefaults)
            assertTrue("defaults unavailable: Unauthorized" in breadcrumbs())
        }

    @Test
    fun `no active account has no defaults`() =
        runTest(dispatcher) {
            val state = viewModel(FakeAccountRepository()).state.value
            assertNull(state.postingDefaults)
            assertFalse(state.isLoadingDefaults)
        }

    @Test
    fun `switching accounts reloads the defaults`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.switchTo(second.key)
            runCurrent()
            assertEquals(
                Visibility.FollowersOnly,
                viewModel.state.value.postingDefaults
                    ?.visibility,
            )
        }

    @Test
    fun `a slow load of the previous account is dropped`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<EditableProfile>>()
            firstSession.profiles.editableProfile = { answer.await() }
            val viewModel = viewModel()
            viewModel.switchTo(second.key)
            runCurrent()
            answer.complete(profile(Visibility.Public))
            runCurrent()
            assertEquals(
                Visibility.FollowersOnly,
                viewModel.state.value.postingDefaults
                    ?.visibility,
            )
        }

    @Test
    fun `saves a new visibility`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Unit>>()
            firstSession.profiles.updatePostingDefaults = { answer.await() }
            val viewModel = viewModel()
            viewModel.setDefaultVisibility(Visibility.Direct)
            runCurrent()
            assertEquals(
                Visibility.Direct,
                viewModel.state.value.postingDefaults
                    ?.visibility,
            )
            answer.complete(Outcome.Success(Unit))
            runCurrent()
            assertEquals("posting defaults Direct true", firstSession.profiles.calls.last())
            assertTrue("defaults saved" in breadcrumbs())
        }

    @Test
    fun `saves the sensitive switch`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setDefaultSensitive(false)
            runCurrent()
            assertEquals("posting defaults Unlisted false", firstSession.profiles.calls.last())
            assertEquals(PostingDefaults(Visibility.Unlisted, false), viewModel.state.value.postingDefaults)
        }

    @Test
    fun `a failed save is put back and noted`() =
        runTest(dispatcher) {
            firstSession.profiles.updatePostingDefaults = { Outcome.Failure(SessionError.Unauthorized) }
            val viewModel = viewModel()
            viewModel.setDefaultVisibility(Visibility.Direct)
            runCurrent()
            assertEquals(
                Visibility.Unlisted,
                viewModel.state.value.postingDefaults
                    ?.visibility,
            )
            assertTrue(viewModel.state.value.hasDefaultsSaveFailed)
            assertTrue("defaults save failed: Unauthorized" in breadcrumbs())

            firstSession.profiles.updatePostingDefaults = { Outcome.Success(Unit) }
            viewModel.setDefaultVisibility(Visibility.Direct)
            runCurrent()
            assertEquals(
                Visibility.Direct,
                viewModel.state.value.postingDefaults
                    ?.visibility,
            )
            assertFalse(viewModel.state.value.hasDefaultsSaveFailed)
        }

    @Test
    fun `a save without a session is put back`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            isSignedOut = true
            viewModel.setDefaultSensitive(false)
            runCurrent()
            assertEquals(PostingDefaults(Visibility.Unlisted, true), viewModel.state.value.postingDefaults)
            assertTrue(viewModel.state.value.hasDefaultsSaveFailed)
        }

    @Test
    fun `a late failure leaves another account's defaults alone`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Unit>>()
            firstSession.profiles.updatePostingDefaults = { answer.await() }
            val viewModel = viewModel()
            viewModel.setDefaultVisibility(Visibility.Direct)
            runCurrent()
            viewModel.switchTo(second.key)
            runCurrent()
            answer.complete(Outcome.Failure(SessionError.NotFound))
            runCurrent()
            assertEquals(
                Visibility.FollowersOnly,
                viewModel.state.value.postingDefaults
                    ?.visibility,
            )
            assertFalse(viewModel.state.value.hasDefaultsSaveFailed)
        }

    @Test
    fun `a change before the defaults load does nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(scope = this)
            viewModel.setDefaultVisibility(Visibility.Direct)
            runCurrent()
            assertEquals(emptyList(), saves())
        }

    /** The timelines offered to the first account on a server with [features]. */
    private fun TestScope.choicesWith(vararg features: Capability): List<DefaultTimeline> {
        firstSession = session(first.key, Visibility.Unlisted, features.toSet())
        return viewModel().state.value.timelineChoices
    }

    @Test
    fun `shows the timeline the active account opens on`() =
        runTest(dispatcher) {
            timelines.set(first.key, DefaultTimeline.Federated)
            assertEquals(DefaultTimeline.Federated, viewModel().state.value.defaultTimeline)
        }

    @Test
    fun `offers Connected where the server ranks it`() =
        runTest(dispatcher) {
            val choices = choicesWith(Capability.ConnectedTimeline, Capability.TrendingPosts)
            assertEquals(
                listOf(
                    DefaultTimeline.Home,
                    DefaultTimeline.Local,
                    DefaultTimeline.Federated,
                    DefaultTimeline.Connected,
                ),
                choices,
            )
            assertTrue("discovery timeline offered: Connected" in breadcrumbs())
        }

    @Test
    fun `offers trending where the server has only trends`() =
        runTest(dispatcher) {
            val choices = choicesWith(Capability.TrendingPosts)
            assertEquals(
                listOf(
                    DefaultTimeline.Home,
                    DefaultTimeline.Local,
                    DefaultTimeline.Federated,
                    DefaultTimeline.Trending,
                ),
                choices,
            )
        }

    @Test
    fun `offers only home, local and federated elsewhere`() =
        runTest(dispatcher) {
            assertEquals(
                listOf(DefaultTimeline.Home, DefaultTimeline.Local, DefaultTimeline.Federated),
                choicesWith(),
            )
            assertTrue("discovery timeline offered: none" in breadcrumbs())
        }

    @Test
    fun `choosing a timeline keeps it for the active account`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.setDefaultTimeline(DefaultTimeline.Local)
            runCurrent()
            assertEquals(listOf(first.key to DefaultTimeline.Local), timelines.kept)
            assertEquals(DefaultTimeline.Local, viewModel.state.value.defaultTimeline)
            assertTrue("default timeline requested: Local for https://example.social" in breadcrumbs())
        }

    @Test
    fun `without an active account nothing is offered or kept`() =
        runTest(dispatcher) {
            val viewModel = viewModel(FakeAccountRepository())
            viewModel.setDefaultTimeline(DefaultTimeline.Local)
            runCurrent()
            assertEquals(emptyList(), viewModel.state.value.timelineChoices)
            assertEquals(DefaultTimeline.Home, viewModel.state.value.defaultTimeline)
            assertEquals(emptyList(), timelines.kept)
            assertTrue("default timeline not kept: no active account" in breadcrumbs())
        }
}
