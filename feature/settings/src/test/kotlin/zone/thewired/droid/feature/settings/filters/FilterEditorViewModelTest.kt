package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.FilterKeyword
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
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
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class FilterEditorViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.FilterGroups)))
    private val plain = FakeAccountSession(key, Capabilities.NONE)
    private val saved =
        ContentFilter(
            id = "12",
            title = "spoilers",
            contexts = setOf(FilterContext.Home, FilterContext.Account),
            action = FilterAction.Hide,
            keywords =
                listOf(
                    FilterKeyword(id = "31", keyword = "finale", isWholeWord = true),
                    FilterKeyword(id = "32", keyword = "season 3", isWholeWord = false),
                ),
            expiresAt = FixedClock.now() + 1.hours,
        )
    private var created: FilterDraft? = null
    private var updated: Pair<String, FilterDraft>? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        listOf(session, plain).forEach { fake ->
            fake.filters.filters = { Outcome.Success(listOf(saved)) }
            fake.filters.create = { draft ->
                created = draft
                Outcome.Success(saved)
            }
            fake.filters.update = { id, draft ->
                updated = id to draft
                Outcome.Success(saved)
            }
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        filterId: String? = null,
        sessions: SessionProvider = SessionProvider { session },
    ) = FilterEditorViewModel(
        account = key.storageKey,
        filterId = filterId,
        sessions = sessions,
        clock = FixedClock,
        log = diagnostics.log,
    )

    private fun TestScope.collectEvents(viewModel: FilterEditorViewModel): List<FilterEditorEvent> {
        val events = mutableListOf<FilterEditorEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** A new filter with a title and one keyword, ready to save. */
    private fun TestScope.filledViewModel(): FilterEditorViewModel {
        val viewModel = newViewModel()
        runCurrent()
        viewModel.title.setTextAndPlaceCursorAtEnd("spoilers")
        viewModel.type(index = 0, keyword = " finale ")
        return viewModel
    }

    private fun FilterEditorViewModel.type(
        index: Int,
        keyword: String,
    ) {
        keywords[index].text.setTextAndPlaceCursorAtEnd(keyword)
    }

    private fun FilterEditorViewModel.words(): List<String> =
        keywords.map { row ->
            val typed = row.text.text
            typed.toString()
        }

    @Test
    fun `a new filter starts with one empty keyword and the default contexts`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(listOf(""), viewModel.words())
            assertNull(viewModel.keywords.single().id)
            assertEquals(FilterEditorUiState(), viewModel.state.value)
            assertTrue(session.filters.calls.isEmpty())
        }

    @Test
    fun `loads an existing filter`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(filterId = "12")
            assertTrue(viewModel.state.value.isLoading)
            runCurrent()
            assertEquals("spoilers", viewModel.title.text.toString())
            assertEquals(listOf("31", "32"), viewModel.keywords.map { it.id })
            assertEquals(listOf("finale", "season 3"), viewModel.words())
            assertEquals(listOf(true, false), viewModel.keywords.map { it.isWholeWord })
            val expected =
                FilterEditorUiState(
                    contexts = saved.contexts,
                    action = FilterAction.Hide,
                    expiry = FilterExpiry.Kept,
                    expiresAt = saved.expiresAt,
                )
            assertEquals(expected, viewModel.state.value)
        }

    @Test
    fun `an expired filter starts with no expiry`() =
        runTest(dispatcher) {
            val past = FixedClock.now() - 1.hours
            session.filters.filters = { Outcome.Success(listOf(saved.copy(expiresAt = past))) }
            val viewModel = newViewModel(filterId = "12")
            runCurrent()
            assertEquals(FilterExpiry.Never, viewModel.state.value.expiry)
            assertEquals(past, viewModel.state.value.expiresAt)
            viewModel.setExpiry(FilterExpiry.Kept)
            viewModel.save()
            runCurrent()
            assertEquals(1L, updated?.run { second.expiresInSeconds })
        }

    @Test
    fun `an unknown filter is not found`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(filterId = "99")
            runCurrent()
            assertEquals(SessionError.NotFound, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `shows a load failure`() =
        runTest(dispatcher) {
            session.filters.filters = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = newViewModel(filterId = "12")
            runCurrent()
            assertEquals(SessionError.Network("down"), viewModel.state.value.error)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `a missing session is unauthorized when loading and when saving`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(filterId = "12", sessions = SessionProvider { null })
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            viewModel.title.setTextAndPlaceCursorAtEnd("spoilers")
            viewModel.addKeyword()
            viewModel.type(index = 0, keyword = "finale")
            viewModel.save()
            runCurrent()
            assertEquals(SessionError.Unauthorized, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isSaving)
        }

    @Test
    fun `creates a filter`() =
        runTest(dispatcher) {
            val viewModel = filledViewModel()
            val events = collectEvents(viewModel)
            viewModel.save()
            runCurrent()
            val expected =
                FilterDraft(
                    title = "spoilers",
                    contexts = DEFAULT_CONTEXTS,
                    action = FilterAction.Warn,
                    keywords = listOf(FilterKeyword(id = null, keyword = "finale", isWholeWord = true)),
                )
            assertEquals(expected, created)
            assertEquals(listOf(FilterEditorEvent.Saved), events)
        }

    @Test
    fun `updates a filter, removing a keyword`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(filterId = "12")
            runCurrent()
            viewModel.removeKeyword(1)
            viewModel.addKeyword()
            viewModel.type(index = 1, keyword = "spoiler")
            viewModel.save()
            runCurrent()
            assertEquals("12", updated?.first)
            val kept = FilterKeyword(id = "31", keyword = "finale", isWholeWord = true)
            val added = FilterKeyword(id = null, keyword = "spoiler", isWholeWord = true)
            assertEquals(listOf(kept, added), updated?.run { second.keywords })
            assertEquals(listOf("32"), updated?.run { second.removedKeywordIds })
        }

    @Test
    fun `keeps an existing expiry`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(filterId = "12")
            runCurrent()
            viewModel.save()
            runCurrent()
            assertEquals(3_600L, updated?.run { second.expiresInSeconds })
        }

    @Test
    fun `sends the chosen expiry`() =
        runTest(dispatcher) {
            val viewModel = filledViewModel()
            viewModel.setExpiry(FilterExpiry.Day)
            viewModel.save()
            runCurrent()
            assertEquals(86_400L, created?.expiresInSeconds)
        }

    @Test
    fun `refuses to save without a title`() =
        runTest(dispatcher) {
            val viewModel = filledViewModel()
            viewModel.title.setTextAndPlaceCursorAtEnd("  ")
            viewModel.save()
            runCurrent()
            assertEquals(FilterProblem.NoTitle, viewModel.state.value.problem)
            assertTrue(session.filters.calls.isEmpty())
        }

    @Test
    fun `refuses to save without a keyword`() =
        runTest(dispatcher) {
            val viewModel = filledViewModel()
            viewModel.type(index = 0, keyword = "  ")
            viewModel.addKeyword()
            viewModel.save()
            runCurrent()
            assertEquals(FilterProblem.NoKeyword, viewModel.state.value.problem)
            assertTrue(session.filters.calls.isEmpty())
        }

    @Test
    fun `refuses to save without a context`() =
        runTest(dispatcher) {
            val viewModel = filledViewModel()
            DEFAULT_CONTEXTS.forEach { viewModel.setContext(context = it, isOn = false) }
            viewModel.save()
            runCurrent()
            assertEquals(FilterProblem.NoContext, viewModel.state.value.problem)
            assertTrue(session.filters.calls.isEmpty())
        }

    @Test
    fun `shows a save failure`() =
        runTest(dispatcher) {
            session.filters.create = { Outcome.Failure(SessionError.Forbidden) }
            val viewModel = filledViewModel()
            val events = collectEvents(viewModel)
            viewModel.save()
            runCurrent()
            assertFalse(viewModel.state.value.isSaving)
            assertEquals(SessionError.Forbidden, viewModel.state.value.error)
            assertTrue(events.isEmpty())
        }

    @Test
    fun `ignores a second save while saving`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            session.filters.create = {
                gate.await()
                Outcome.Success(saved)
            }
            val viewModel = filledViewModel()
            viewModel.save()
            runCurrent()
            assertTrue(viewModel.state.value.isSaving)
            viewModel.save()
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf("create spoilers"), session.filters.calls)
        }

    @Test
    fun `without filter groups, the action is hide and one keyword is the title`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { plain })
            runCurrent()
            assertFalse(viewModel.state.value.hasFilterGroups)
            viewModel.setAction(FilterAction.Warn)
            assertEquals(FilterAction.Hide, viewModel.state.value.action)
            viewModel.addKeyword()
            assertEquals(1, viewModel.keywords.size)
            assertFalse(FilterContext.Account in viewModel.state.value.contexts)
            viewModel.type(index = 0, keyword = "finale")
            viewModel.save()
            runCurrent()
            val expected =
                FilterDraft(
                    title = "finale",
                    contexts = DEFAULT_CONTEXTS,
                    action = FilterAction.Hide,
                    keywords = listOf(FilterKeyword(id = null, keyword = "finale", isWholeWord = true)),
                )
            assertEquals(expected, created)
        }

    @Test
    fun `without filter groups, a loaded filter hides and skips profiles`() =
        runTest(dispatcher) {
            plain.filters.filters = { Outcome.Success(listOf(saved.copy(action = FilterAction.Warn))) }
            val viewModel = newViewModel(filterId = "12", sessions = SessionProvider { plain })
            runCurrent()
            assertEquals(FilterAction.Hide, viewModel.state.value.action)
            assertEquals(setOf(FilterContext.Home), viewModel.state.value.contexts)
        }

    @Test
    fun `setWholeWord and setContext change the state`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.setWholeWord(index = 0, isWholeWord = false)
            viewModel.setContext(context = FilterContext.Account, isOn = true)
            viewModel.setAction(FilterAction.Hide)
            assertFalse(viewModel.keywords.single().isWholeWord)
            assertEquals(DEFAULT_CONTEXTS + FilterContext.Account, viewModel.state.value.contexts)
            assertEquals(FilterAction.Hide, viewModel.state.value.action)
        }

    @Test
    fun `removeKeyword with no such row changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            viewModel.removeKeyword(5)
            viewModel.removeKeyword(-1)
            viewModel.setWholeWord(index = 5, isWholeWord = false)
            assertEquals(1, viewModel.keywords.size)
            assertTrue(viewModel.keywords.single().isWholeWord)
        }

    private object FixedClock : Clock {
        override fun now(): Instant = Instant.parse("2026-12-01T00:00:00Z")
    }
}
