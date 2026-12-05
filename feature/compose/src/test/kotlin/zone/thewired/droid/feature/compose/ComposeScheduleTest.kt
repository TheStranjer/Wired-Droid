package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ScheduledPost
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Scheduling a post in the composer's view model. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeScheduleTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val store = ComposeTestDoubles.FakeDraftStore()

    /** The time the clock of [ComposeTestDoubles.dependencies] is fixed at. */
    private val now = Instant.fromEpochMilliseconds(1_000)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A composer that has loaded, with whatever [store] holds put back. */
    private fun TestScope.composing(): ComposeViewModel {
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                start = ComposeStart(),
                dependencies =
                    ComposeTestDoubles.dependencies(
                        sessions = SessionProvider { session },
                        accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
                        log = diagnostics.log,
                        drafts = store,
                        now = now,
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        return viewModel
    }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ComposeViewModel): List<ComposeEvent> {
        val events = mutableListOf<ComposeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Keeps a draft of a new post that is scheduled for [at]. */
    private fun keepDraftScheduledFor(at: Instant) {
        val draft =
            StoredDraft(
                context = "new",
                text = "kept",
                spoilerText = "",
                isSpoilerShown = false,
                visibility = Visibility.Public,
                isSensitive = false,
                isMarkdown = true,
                media = emptyList(),
                poll = null,
                addressed = emptyList(),
                idempotencyKey = "key",
                scheduledAt = at,
                language = null,
                savedAt = now,
            )
        store.kept.value = mapOf(key.storageKey to listOf(draft))
    }

    @Test
    fun `a schedule is kept in the state`() =
        runTest(dispatcher) {
            val viewModel = composing()
            viewModel.schedule(now + 1.hours)
            assertEquals(now + 1.hours, viewModel.state.value.scheduledAt)
        }

    @Test
    fun `a schedule too soon moves to the earliest time`() =
        runTest(dispatcher) {
            val viewModel = composing()
            viewModel.schedule(now + 1.minutes)
            assertEquals(earliestSchedule(now), viewModel.state.value.scheduledAt)
        }

    @Test
    fun `clearing the schedule sends at once again`() =
        runTest(dispatcher) {
            val viewModel = composing()
            viewModel.schedule(now + 1.hours)
            viewModel.clearSchedule()
            assertNull(viewModel.state.value.scheduledAt)
        }

    @Test
    fun `a scheduled draft is scheduled, not published`() =
        runTest(dispatcher) {
            session.publishing.schedule = { _, at -> Outcome.Success(ScheduledPost(id = "s1", at = at)) }
            val viewModel = composing()
            val events = collectEvents(viewModel)
            typeInto(viewModel.textField, "hi")
            viewModel.schedule(now + 1.hours)
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf("schedule hi at ${now + 1.hours}"), session.publishing.calls)
            assertEquals(listOf<ComposeEvent>(ComposeEvent.Scheduled(now + 1.hours)), events)
            assertEquals("delete new", store.calls.last())
            assertEquals(emptyList(), store.kept.value[key.storageKey].orEmpty())
        }

    @Test
    fun `a failed schedule keeps the composer open`() =
        runTest(dispatcher) {
            val refusal = SessionError.Server(status = 422, message = "too soon")
            session.publishing.schedule = { _, _ -> Outcome.Failure(refusal) }
            val viewModel = composing()
            val events = collectEvents(viewModel)
            typeInto(viewModel.textField, "hi")
            viewModel.schedule(now + 1.hours)
            viewModel.send()
            advanceUntilIdle()
            assertEquals(refusal, viewModel.state.value.sendFailure)
            assertEquals(emptyList(), events)
        }

    @Test
    fun `the schedule is kept with the draft`() =
        runTest(dispatcher) {
            val viewModel = composing()
            typeInto(viewModel.textField, "hi")
            viewModel.schedule(now + 1.hours)
            viewModel.saveDraft()
            assertEquals(
                listOf<Instant?>(now + 1.hours),
                store.kept.value[key.storageKey]
                    .orEmpty()
                    .map { it.scheduledAt },
            )
        }

    @Test
    fun `a restored schedule in the future stays`() =
        runTest(dispatcher) {
            keepDraftScheduledFor(now + 1.hours)
            val viewModel = composing()
            assertEquals(now + 1.hours, viewModel.state.value.scheduledAt)
        }

    @Test
    fun `a restored schedule that is too soon is dropped`() =
        runTest(dispatcher) {
            keepDraftScheduledFor(now + 1.minutes)
            val viewModel = composing()
            assertEquals("kept", viewModel.state.value.text)
            assertNull(viewModel.state.value.scheduledAt)
        }
}
