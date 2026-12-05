package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Where a new post starts: at the account's posting defaults, unless something else was chosen. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeAccountDefaultsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val store = ComposeTestDoubles.FakeDraftStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(replyToId: String? = null) =
        ComposeViewModel(
            account = key.storageKey,
            start = ComposeStart(replyToId = replyToId),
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

    /** Lets the server answer [visibility] as the account's default. */
    private fun answerDefault(visibility: Visibility) {
        session.profiles.editableProfile = { profile(visibility) }
    }

    /** Lets the thread of the post `7` answer with a post seen by [visibility]. */
    private fun answerTarget(visibility: Visibility) {
        val focus = target(visibility = visibility)
        session.timelines.thread = {
            Outcome.Success(PostThread(ancestors = emptyList(), focus = focus, descendants = emptyList()))
        }
    }

    @Test
    fun `a new post starts at the account's default visibility`() =
        runTest(dispatcher) {
            answerDefault(Visibility.Unlisted)
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertEquals(Visibility.Unlisted, viewModel.state.value.visibility)
        }

    @Test
    fun `a default the server does not offer is ignored`() =
        runTest(dispatcher) {
            answerDefault(Visibility.LocalOnly)
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertEquals(Visibility.Public, viewModel.state.value.visibility)
        }

    @Test
    fun `without an answer the post starts public`() =
        runTest(dispatcher) {
            session.profiles.editableProfile = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertEquals(Visibility.Public, viewModel.state.value.visibility)
        }

    @Test
    fun `a visibility the reader picked while loading stays`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<EditableProfile>>()
            session.profiles.editableProfile = { answer.await() }
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.selectVisibility(Visibility.Direct)
            answer.complete(profile(Visibility.Unlisted))
            advanceUntilIdle()
            assertEquals(listOf("editableProfile"), session.profiles.calls)
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
        }

    @Test
    fun `a reply narrows the default to the target's`() =
        runTest(dispatcher) {
            val cases =
                listOf(
                    Visibility.Public to Visibility.FollowersOnly,
                    Visibility.FollowersOnly to Visibility.Public,
                )
            cases.forEach { (default, seen) ->
                answerDefault(default)
                answerTarget(seen)
                val viewModel = newViewModel(replyToId = "7")
                advanceUntilIdle()
                assertEquals(
                    Visibility.FollowersOnly,
                    viewModel.state.value.visibility,
                    "default $default, reply to a $seen post",
                )
            }
        }

    @Test
    fun `a restored draft's visibility wins over the default`() =
        runTest(dispatcher) {
            keepDraft()
            answerDefault(Visibility.Unlisted)
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
        }

    @Test
    fun `starts sensitive when the account says so`() =
        runTest(dispatcher) {
            answerSensitiveByDefault()
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isSensitive)
            val breadcrumbs = diagnostics.log.entries.map { it.message }
            val expected = "account defaults: visibility Unlisted, language none, sensitive true"
            assertTrue(expected in breadcrumbs, breadcrumbs.toString())
        }

    @Test
    fun `a restored draft's flag wins`() =
        runTest(dispatcher) {
            keepDraft()
            answerSensitiveByDefault()
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isSensitive)
        }

    /** Lets the server answer that the account's media starts marked sensitive. */
    private fun answerSensitiveByDefault() {
        session.profiles.editableProfile = {
            Outcome.Success(
                EditableProfile(
                    displayName = "a",
                    note = "",
                    fields = emptyList(),
                    defaultVisibility = Visibility.Unlisted,
                    isSensitiveByDefault = true,
                ),
            )
        }
    }

    /** Keeps a draft of a new post that is direct and not sensitive. */
    private fun keepDraft() {
        val draft =
            StoredDraft(
                context = "new",
                text = "kept words",
                spoilerText = "",
                isSpoilerShown = false,
                visibility = Visibility.Direct,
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
    }
}
