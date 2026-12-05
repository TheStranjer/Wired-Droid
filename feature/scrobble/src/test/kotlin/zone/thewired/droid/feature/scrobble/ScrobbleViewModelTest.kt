package zone.thewired.droid.feature.scrobble

import kotlinx.coroutines.CompletableDeferred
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
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TrackGuess
import zone.thewired.droid.core.trackinfo.TrackLookupChain
import zone.thewired.droid.feature.scrobble.ScrobbleTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ScrobbleViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val lookup = ScrobbleTestDoubles.FakeTrackLookup()
    private val kept = SampleData.scrobble()
    private val drafts = mutableListOf<ScrobbleDraft>()
    private val capable = account(features = setOf(Capability.Scrobbles))
    private val guess =
        TrackGuess(
            title = "Duvet",
            artist = "bôa",
            album = "Twilight",
            lengthMillis = 205_000,
            externalLink = "https://example.com/canonical",
            isArtistGuessed = true,
            source = "fake",
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.scrobbles.scrobble = { draft ->
            drafts += draft
            Outcome.Success(kept)
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        link: String? = null,
        stored: StoredAccount? = capable,
        sessions: SessionProvider = SessionProvider { session },
    ) = ScrobbleViewModel(
        account = key.storageKey,
        link = link,
        sessions = sessions,
        accounts = ScrobbleTestDoubles.FakeAccountRepository(listOfNotNull(stored)),
        lookups = TrackLookupChain(lookups = setOf(lookup), log = diagnostics.log),
        log = diagnostics.log,
    )

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ScrobbleViewModel): List<ScrobbleEvent> {
        val events = mutableListOf<ScrobbleEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Pastes a link into the form of [viewModel] and looks it up. */
    private fun TestScope.lookUpLink(viewModel: ScrobbleViewModel) {
        typeInto(viewModel.linkField, "https://example.com/x")
        viewModel.lookUp()
        advanceUntilIdle()
    }

    /** The texts of the title, artist, album, length and link fields of [viewModel]. */
    private fun fields(viewModel: ScrobbleViewModel): List<String> =
        listOf(
            viewModel.titleField,
            viewModel.artistField,
            viewModel.albumField,
            viewModel.lengthField,
            viewModel.linkField,
        ).map { it.text.toString() }

    @Test
    fun `knows whether the server keeps listens`() =
        runTest(dispatcher) {
            val with = newViewModel()
            val without = newViewModel(stored = account())
            val missing = newViewModel(stored = null)
            advanceUntilIdle()
            assertTrue(with.state.value.isSupported)
            assertFalse(without.state.value.isSupported)
            assertFalse(missing.state.value.isSupported)
        }

    @Test
    fun `fills the form from a found link`() =
        runTest(dispatcher) {
            lookup.answer = { LookupResult.Found(guess) }
            val viewModel = newViewModel()
            lookUpLink(viewModel)
            assertEquals(
                listOf("Duvet", "bôa", "Twilight", "3:25", "https://example.com/canonical"),
                fields(viewModel),
            )
            assertEquals(LookupState.Filled("fake", true), viewModel.state.value.lookup)
        }

    @Test
    fun `leaves the fields a guess does not know empty`() =
        runTest(dispatcher) {
            lookup.answer = {
                LookupResult.Found(TrackGuess(title = "Duvet", externalLink = "https://example.com/x", source = "fake"))
            }
            val viewModel = newViewModel()
            lookUpLink(viewModel)
            assertEquals(listOf("Duvet", "", "", "", "https://example.com/x"), fields(viewModel))
            assertEquals(LookupState.Filled("fake", false), viewModel.state.value.lookup)
        }

    @Test
    fun `says so when no lookup knows the link`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            lookUpLink(viewModel)
            assertEquals(LookupState.Unknown, viewModel.state.value.lookup)
        }

    @Test
    fun `says so when the lookup fails`() =
        runTest(dispatcher) {
            lookup.answer = { LookupResult.Failed("down") }
            val viewModel = newViewModel()
            lookUpLink(viewModel)
            assertEquals(LookupState.Failed, viewModel.state.value.lookup)
        }

    @Test
    fun `does not look up a blank link`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            typeInto(viewModel.linkField, "  ")
            viewModel.lookUp()
            advanceUntilIdle()
            assertEquals(LookupState.Idle, viewModel.state.value.lookup)
            assertEquals(emptyList(), lookup.asked)
        }

    @Test
    fun `does not look up again while looking`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<LookupResult>()
            lookup.answer = { answer.await() }
            val viewModel = newViewModel()
            lookUpLink(viewModel)
            assertEquals(LookupState.Looking, viewModel.state.value.lookup)
            viewModel.lookUp()
            runCurrent()
            assertEquals(1, lookup.asked.size)
            answer.complete(LookupResult.NotHandled)
            advanceUntilIdle()
            assertEquals(LookupState.Unknown, viewModel.state.value.lookup)
        }

    @Test
    fun `starts by looking up a shared link`() =
        runTest(dispatcher) {
            lookup.answer = { LookupResult.Found(guess) }
            val viewModel = newViewModel(link = "https://example.com/x")
            advanceUntilIdle()
            assertEquals(listOf("https://example.com/x"), lookup.asked)
            assertEquals("Duvet", viewModel.titleField.text.toString())
        }

    @Test
    fun `posts the trimmed form`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            typeInto(viewModel.titleField, " Duvet ")
            typeInto(viewModel.artistField, "bôa")
            typeInto(viewModel.lengthField, "3:25")
            viewModel.selectVisibility(Visibility.Unlisted)
            viewModel.send()
            advanceUntilIdle()
            assertEquals(
                listOf(
                    ScrobbleDraft(
                        title = "Duvet",
                        artist = "bôa",
                        lengthMillis = 205_000,
                        visibility = Visibility.Unlisted,
                    ),
                ),
                drafts,
            )
            assertEquals(listOf<ScrobbleEvent>(ScrobbleEvent.Sent(kept)), events)
        }

    @Test
    fun `cannot post without a title or with an unreadable length`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.send()
            typeInto(viewModel.titleField, "Duvet")
            typeInto(viewModel.lengthField, "long")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), session.scrobbles.calls)
        }

    @Test
    fun `cannot post where the server keeps no listens`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(stored = account())
            advanceUntilIdle()
            typeInto(viewModel.titleField, "Duvet")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), session.scrobbles.calls)
        }

    @Test
    fun `tells the latest asker whether the listen is being sent`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Scrobble>>()
            session.scrobbles.scrobble = { answer.await() }
            val viewModel = newViewModel()
            advanceUntilIdle()
            val replaced = mutableListOf<Boolean>()
            val reports = mutableListOf<Boolean>()
            viewModel.reportSending { replaced += it }
            runCurrent()
            viewModel.reportSending { reports += it }
            typeInto(viewModel.titleField, "Duvet")
            viewModel.send()
            advanceUntilIdle()
            answer.complete(Outcome.Success(kept))
            advanceUntilIdle()
            assertEquals(listOf(false), replaced)
            assertEquals(listOf(false, true, false), reports)
        }

    @Test
    fun `is sending until the server answers`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Scrobble>>()
            session.scrobbles.scrobble = { answer.await() }
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.titleField, "Duvet")
            viewModel.send()
            runCurrent()
            assertTrue(viewModel.state.value.isSending)
            viewModel.send()
            runCurrent()
            assertEquals(listOf("scrobble Duvet"), session.scrobbles.calls)
            answer.complete(Outcome.Success(kept))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `tells the reader when posting fails`() =
        runTest(dispatcher) {
            session.scrobbles.scrobble = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            typeInto(viewModel.titleField, "Duvet")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf<ScrobbleEvent>(ScrobbleEvent.ShowError(SessionError.Network("down"))), events)
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `ignores a visibility a listen cannot have`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.selectVisibility(Visibility.LocalOnly)
            assertEquals(Visibility.Public, viewModel.state.value.visibility)
        }

    @Test
    fun `a missing session counts as signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            typeInto(viewModel.titleField, "Duvet")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf<ScrobbleEvent>(ScrobbleEvent.ShowError(SessionError.Unauthorized)), events)
        }
}
