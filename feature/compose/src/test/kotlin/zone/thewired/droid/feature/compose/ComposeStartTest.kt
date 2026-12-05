package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** What the composer starts from: direct, addressed to someone, both or neither. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeStartTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val store = ComposeTestDoubles.FakeDraftStore()
    private val mention = "@lain@wired.test"

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(start: ComposeStart) =
        ComposeViewModel(
            account = key.storageKey,
            start = start,
            dependencies =
                ComposeTestDoubles.dependencies(
                    sessions = SessionProvider { session },
                    accounts = ComposeTestDoubles.FakeAccountRepository(listOf(account())),
                    log = diagnostics.log,
                    drafts = store,
                ),
            savedState = SavedStateHandle(),
        )

    /** The account's profile as the server answers it, with [visibility] as the default. */
    private fun profile(visibility: Visibility): Outcome<EditableProfile> =
        Outcome.Success(
            EditableProfile(displayName = "a", note = "", fields = emptyList(), defaultVisibility = visibility),
        )

    private fun hasLogged(message: String): Boolean = diagnostics.log.entries.any { it.message == message }

    @Test
    fun `a direct start picks direct visibility`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ComposeStart(isDirect = true))
            runCurrent()
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
            assertTrue(hasLogged("direct start"))
        }

    @Test
    fun `a direct start is direct while the server is still asked`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<EditableProfile>>()
            session.profiles.editableProfile = { answer.await() }
            val viewModel = newViewModel(ComposeStart(isDirect = true))
            runCurrent()
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
            answer.complete(profile(Visibility.Public))
            runCurrent()
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
        }

    @Test
    fun `a direct start wins over the account default`() =
        runTest(dispatcher) {
            session.profiles.editableProfile = { profile(Visibility.Unlisted) }
            val viewModel = newViewModel(ComposeStart(isDirect = true))
            runCurrent()
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
        }

    @Test
    fun `a mention starts the text`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ComposeStart(mention = mention))
            runCurrent()
            assertEquals("$mention ", viewModel.textField.text.toString())
            assertEquals("$mention ", viewModel.state.value.text)
            assertEquals(Visibility.Public, viewModel.state.value.visibility)
        }

    @Test
    fun `a mention left untouched is not worth keeping`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ComposeStart(mention = mention))
            advanceUntilIdle()
            store.calls.clear()
            viewModel.saveDraft()
            assertEquals(listOf("delete new"), store.calls)
        }

    @Test
    fun `a direct message to someone starts with both`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ComposeStart(isDirect = true, mention = mention))
            runCurrent()
            assertEquals("$mention ", viewModel.textField.text.toString())
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
        }

    @Test
    fun `a plain start changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(ComposeStart())
            runCurrent()
            assertEquals("", viewModel.textField.text.toString())
            assertEquals(Visibility.Public, viewModel.state.value.visibility)
        }

    @Test
    fun `a restored draft keeps its text over the mention`() =
        runTest(dispatcher) {
            val draft =
                StoredDraft(
                    context = "new",
                    text = "hello",
                    spoilerText = "",
                    isSpoilerShown = false,
                    visibility = Visibility.Public,
                    isSensitive = false,
                    isMarkdown = true,
                    media = emptyList(),
                    poll = null,
                    addressed = emptyList(),
                    idempotencyKey = "kept-key",
                    scheduledAt = null,
                    language = null,
                    savedAt = Instant.fromEpochMilliseconds(500),
                )
            store.kept.value = mapOf(key.storageKey to listOf(draft))
            val viewModel = newViewModel(ComposeStart(mention = mention))
            runCurrent()
            assertEquals("hello", viewModel.textField.text.toString())
            assertEquals("hello", viewModel.state.value.text)
        }
}
