package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.account
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** The language of a post in the composer's view model. */
@OptIn(ExperimentalCoroutinesApi::class)
class ComposeLanguageTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val store = ComposeTestDoubles.FakeDraftStore()

    /** Every draft handed to the server to publish. */
    private val published = mutableListOf<PostDraft>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.publish = { draft ->
            published += draft
            Outcome.Success(SampleData.post("1"))
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Lets the server answer [language] as the account's default post language. */
    private fun answerDefault(language: String) {
        session.profiles.editableProfile = {
            Outcome.Success(
                EditableProfile(displayName = "a", note = "", fields = emptyList(), defaultLanguage = language),
            )
        }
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
                    ),
                savedState = SavedStateHandle(),
            )
        advanceUntilIdle()
        return viewModel
    }

    /** Types a post, sends it and returns the language it went out with. */
    private fun TestScope.sentLanguage(viewModel: ComposeViewModel): String? {
        typeInto(viewModel.textField, "hi")
        viewModel.send()
        advanceUntilIdle()
        return published.single().language
    }

    @Test
    fun `a new post starts in the account's language`() =
        runTest(dispatcher) {
            answerDefault("de")
            val viewModel = composing()
            assertEquals("de", viewModel.state.value.language)
            assertEquals("de", viewModel.state.value.defaultLanguage)
            val breadcrumbs = diagnostics.log.entries.map { it.message }
            assertContains(breadcrumbs, "account defaults: visibility none, language de, sensitive false")
        }

    @Test
    fun `without a default the post is automatic`() =
        runTest(dispatcher) {
            session.profiles.editableProfile = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = composing()
            assertNull(viewModel.state.value.language)
            assertNull(viewModel.state.value.defaultLanguage)
        }

    @Test
    fun `the language is sent with the post`() =
        runTest(dispatcher) {
            val viewModel = composing()
            viewModel.selectLanguage("fr")
            assertEquals("fr", sentLanguage(viewModel))
            assertContains(diagnostics.log.entries.map { it.message }, "language selected: fr")
        }

    @Test
    fun `automatic sends no language`() =
        runTest(dispatcher) {
            answerDefault("de")
            val viewModel = composing()
            viewModel.selectLanguage(null)
            assertNull(sentLanguage(viewModel))
            assertContains(diagnostics.log.entries.map { it.message }, "language selected: automatic")
        }

    @Test
    fun `the language is kept with the draft`() =
        runTest(dispatcher) {
            val viewModel = composing()
            typeInto(viewModel.textField, "hi")
            viewModel.selectLanguage("fr")
            viewModel.saveDraft()
            assertEquals(
                listOf<String?>("fr"),
                store.kept.value[key.storageKey]
                    .orEmpty()
                    .map { it.language },
            )
        }

    @Test
    fun `a restored draft's language wins over the default`() =
        runTest(dispatcher) {
            keepAutomaticDraft()
            answerDefault("de")
            val viewModel = composing()
            assertEquals("kept words", viewModel.state.value.text)
            assertNull(viewModel.state.value.language)
            assertEquals("de", viewModel.state.value.defaultLanguage)
        }

    /** Keeps a draft of a new post whose language is automatic. */
    private fun keepAutomaticDraft() {
        val draft =
            StoredDraft(
                context = "new",
                text = "kept words",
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
    }
}
