package zone.thewired.droid.feature.compose

import androidx.lifecycle.SavedStateHandle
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
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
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

@OptIn(ExperimentalCoroutinesApi::class)
class ComposeViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val published = SampleData.post("99")
    private val drafts = mutableListOf<PostDraft>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.publishing.publish = { draft ->
            drafts += draft.copy(idempotencyKey = null)
            Outcome.Success(published)
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        replyToId: String? = null,
        stored: StoredAccount? = account(),
        sessions: SessionProvider = SessionProvider { session },
        accountKey: String = key.storageKey,
    ) = ComposeViewModel(
        account = accountKey,
        replyToId = replyToId,
        quoteId = null,
        dependencies =
            ComposeTestDoubles.dependencies(
                sessions = sessions,
                accounts = ComposeTestDoubles.FakeAccountRepository(listOfNotNull(stored)),
                log = diagnostics.log,
            ),
        savedState = SavedStateHandle(),
    )

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ComposeViewModel): List<ComposeEvent> {
        val events = mutableListOf<ComposeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Lets the thread of the post `7` answer with [focus]. */
    private fun answerThread(focus: Post) {
        val thread = PostThread(ancestors = emptyList(), focus = focus, descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
    }

    @Test
    fun `starts a new post with the defaults`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            assertEquals(
                ComposeUiState(
                    text = "",
                    spoilerText = "",
                    isSpoilerShown = false,
                    visibility = Visibility.Public,
                    replyTo = null,
                    maxCharacters = 500,
                    accountHandle = account().handle.toString(),
                    availableVisibilities =
                        listOf(Visibility.Public, Visibility.Unlisted, Visibility.FollowersOnly, Visibility.Direct),
                    isSending = false,
                    isLoadingReply = false,
                    isPollAvailable = false,
                    limits = ServerLimits.DEFAULT,
                    attachments = emptyList(),
                    isSensitive = false,
                    poll = null,
                ),
                viewModel.state.value,
            )
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `takes the limit of the account's server`() =
        runTest(dispatcher) {
            val limits = ServerLimits.DEFAULT.copy(maxCharacters = 300)
            val viewModel = newViewModel(stored = account(limits = limits))
            advanceUntilIdle()
            assertEquals(300, viewModel.state.value.maxCharacters)
            assertEquals(300, viewModel.state.value.remaining)
        }

    @Test
    fun `offers local only posts only where the server has them`() =
        runTest(dispatcher) {
            val without = newViewModel()
            val with = newViewModel(stored = account(features = setOf(Capability.LocalOnlyPosts)))
            advanceUntilIdle()
            assertFalse(Visibility.LocalOnly in without.state.value.availableVisibilities)
            assertEquals(Visibility.entries, with.state.value.availableVisibilities)
        }

    @Test
    fun `selects a visibility the server offers and ignores one it does not`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.selectVisibility(Visibility.FollowersOnly)
            assertEquals(Visibility.FollowersOnly, viewModel.state.value.visibility)
            viewModel.selectVisibility(Visibility.LocalOnly)
            assertEquals(Visibility.FollowersOnly, viewModel.state.value.visibility)
        }

    @Test
    fun `counts code points so an emoji is one character`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.textField, "a😀😀")
            assertEquals(497, viewModel.state.value.remaining)
        }

    @Test
    fun `counts the warning only while it is shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.textField, "hello")
            typeInto(viewModel.spoilerField, "spoil😀")
            assertEquals(495, viewModel.state.value.remaining)
            viewModel.toggleSpoiler()
            assertEquals(489, viewModel.state.value.remaining)
            viewModel.toggleSpoiler()
            assertEquals(495, viewModel.state.value.remaining)
        }

    @Test
    fun `can send text that fits while nothing is being sent`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(stored = account(limits = ServerLimits.DEFAULT.copy(maxCharacters = 5)))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.canSend())
            typeInto(viewModel.textField, "  \n ")
            assertFalse(viewModel.state.value.canSend())
            typeInto(viewModel.textField, "12345")
            assertTrue(viewModel.state.value.canSend())
            typeInto(viewModel.textField, "123456")
            assertEquals(-1, viewModel.state.value.remaining)
            assertFalse(viewModel.state.value.canSend())
            assertFalse(
                viewModel.state.value
                    .copy(text = "1", isSending = true)
                    .canSend(),
            )
        }

    @Test
    fun `a warning can make the post too long`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(stored = account(limits = ServerLimits.DEFAULT.copy(maxCharacters = 5)))
            advanceUntilIdle()
            typeInto(viewModel.textField, "123")
            typeInto(viewModel.spoilerField, "456")
            assertTrue(viewModel.state.value.canSend())
            viewModel.toggleSpoiler()
            assertFalse(viewModel.state.value.canSend())
        }

    @Test
    fun `a reply starts with the author and the mentioned accounts but not the own one`() =
        runTest(dispatcher) {
            val alice = Handle("alice", "a.example")
            val lain = Handle("lain", "wired.example")
            val bob = Handle("Bob", "b.example")
            answerThread(target(mentions = listOf(ComposeTestDoubles.me, alice, lain, alice, bob)))
            val viewModel = newViewModel(replyToId = "7")
            assertTrue(viewModel.state.value.isLoadingReply)
            advanceUntilIdle()
            val state = viewModel.state.value
            assertEquals("@lain@wired.example @alice@a.example @Bob@b.example ", state.text)
            assertEquals(emptyList(), state.addressed)
            assertEquals(target().id, state.replyTo?.id)
            assertFalse(state.isLoadingReply)
            assertEquals(listOf("thread 7"), session.timelines.calls)
        }

    @Test
    fun `where the server addresses replies the text starts empty and the accounts are listed`() =
        runTest(dispatcher) {
            val alice = Handle("alice", "a.example")
            val lain = Handle("lain", "wired.example")
            val bob = Handle("Bob", "b.example")
            answerThread(target(mentions = listOf(ComposeTestDoubles.me, alice, lain, alice, bob)))
            val stored = account(features = setOf(Capability.ExplicitAddressing))
            val viewModel = newViewModel(replyToId = "7", stored = stored)
            advanceUntilIdle()
            assertEquals("", viewModel.state.value.text)
            assertEquals("", viewModel.textField.text.toString())
            assertEquals(listOf(lain, alice, bob), viewModel.state.value.addressed)
        }

    @Test
    fun `an addressed reply sends its accounts with the draft`() =
        runTest(dispatcher) {
            val alice = Handle("alice", "a.example")
            val lain = Handle("lain", "wired.example")
            answerThread(target(mentions = listOf(alice)))
            val stored = account(features = setOf(Capability.ExplicitAddressing))
            val viewModel = newViewModel(replyToId = "7", stored = stored)
            advanceUntilIdle()
            typeInto(viewModel.textField, "hi")
            viewModel.send()
            advanceUntilIdle()
            val draft = drafts.single()
            assertEquals("hi", draft.text)
            assertEquals("7", draft.replyToId)
            assertEquals(listOf(lain, alice), draft.addressed)
        }

    @Test
    fun `a reply to the own post mentions only the others`() =
        runTest(dispatcher) {
            val own = target(mentions = listOf(Handle("alice", "a.example")))
            answerThread(own.copy(author = own.author.copy(handle = ComposeTestDoubles.me)))
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            assertEquals("@alice@a.example ", viewModel.state.value.text)
        }

    @Test
    fun `a reply mentions everybody when the own account is unknown`() =
        runTest(dispatcher) {
            answerThread(target(mentions = listOf(ComposeTestDoubles.me)))
            val viewModel = newViewModel(replyToId = "7", stored = null)
            advanceUntilIdle()
            assertEquals("@lain@wired.example @me@example.com ", viewModel.state.value.text)
        }

    @Test
    fun `a reply is never more open than the post it answers`() =
        runTest(dispatcher) {
            val expected =
                mapOf(
                    Visibility.Public to Visibility.Public,
                    Visibility.Unlisted to Visibility.Unlisted,
                    Visibility.FollowersOnly to Visibility.FollowersOnly,
                    Visibility.Direct to Visibility.Direct,
                    Visibility.LocalOnly to Visibility.FollowersOnly,
                )
            expected.forEach { (seen, replied) ->
                answerThread(target(visibility = seen))
                val viewModel = newViewModel(replyToId = "7")
                advanceUntilIdle()
                assertEquals(replied, viewModel.state.value.visibility, "a reply to a $seen post")
            }
        }

    @Test
    fun `a reply to a local only post stays local only where the server has them`() =
        runTest(dispatcher) {
            answerThread(target(visibility = Visibility.LocalOnly))
            val local = account(features = setOf(Capability.LocalOnlyPosts))
            val viewModel = newViewModel(replyToId = "7", stored = local)
            advanceUntilIdle()
            assertEquals(Visibility.LocalOnly, viewModel.state.value.visibility)
        }

    @Test
    fun `a reply keeps a more restricted visibility the reader chose before the post arrived`() =
        runTest(dispatcher) {
            answerThread(target(visibility = Visibility.Unlisted, spoilerText = "  "))
            val viewModel = newViewModel(replyToId = "7")
            viewModel.selectVisibility(Visibility.Direct)
            typeInto(viewModel.textField, "typed")
            advanceUntilIdle()
            assertEquals(Visibility.Direct, viewModel.state.value.visibility)
            assertEquals("typed", viewModel.state.value.text)
            assertEquals("typed", viewModel.textField.text.toString())
            assertFalse(viewModel.state.value.isSpoilerShown)
        }

    @Test
    fun `a reply copies and shows the content warning of the post`() =
        runTest(dispatcher) {
            answerThread(target(spoilerText = "food"))
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            assertEquals("food", viewModel.state.value.spoilerText)
            assertTrue(viewModel.state.value.isSpoilerShown)
        }

    @Test
    fun `keeps why the post to reply to cannot be loaded and stays a reply`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(replyToId = "7")
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            assertEquals(emptyList(), events)
            assertEquals(SessionError.NotFound, viewModel.state.value.replyFailure)
            assertTrue(viewModel.state.value.isReply)
            assertFalse(viewModel.state.value.isLoadingReply)
            assertEquals("", viewModel.state.value.text)
        }

    @Test
    fun `an account without a session cannot load a reply or send`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(replyToId = "7", sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            typeInto(viewModel.textField, "hello")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), events)
            assertEquals(emptyList(), session.publishing.calls)
            assertEquals(SessionError.Unauthorized, viewModel.state.value.replyFailure)
            assertEquals("hello", viewModel.state.value.text)
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `a malformed account behaves like a missing one`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(accountKey = "nonsense")
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            typeInto(viewModel.textField, "hello")
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), events)
            assertEquals(SessionError.Unauthorized, viewModel.state.value.sendFailure)
            assertEquals(500, viewModel.state.value.maxCharacters)
        }

    @Test
    fun `sends the draft and announces the new post`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            typeInto(viewModel.textField, "hello")
            viewModel.selectVisibility(Visibility.Unlisted)
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf(PostDraft(text = "hello", visibility = Visibility.Unlisted)), drafts)
            assertEquals(listOf<ComposeEvent>(ComposeEvent.Sent(published)), events)
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `sends the warning only while it is shown and names the post it answers`() =
        runTest(dispatcher) {
            answerThread(target(visibility = Visibility.FollowersOnly))
            val viewModel = newViewModel(replyToId = "7")
            advanceUntilIdle()
            typeInto(viewModel.spoilerField, "food")
            viewModel.send()
            advanceUntilIdle()
            val reply = PostDraft(text = "@lain@wired.example ", visibility = Visibility.FollowersOnly, replyToId = "7")
            assertEquals(listOf(reply), drafts)
            viewModel.toggleSpoiler()
            viewModel.send()
            advanceUntilIdle()
            assertEquals(listOf(reply, reply.copy(spoilerText = "food")), drafts)
        }

    @Test
    fun `is sending until the server answers`() =
        runTest(dispatcher) {
            val answer = CompletableDeferred<Outcome<Post>>()
            session.publishing.publish = { answer.await() }
            val viewModel = newViewModel()
            advanceUntilIdle()
            typeInto(viewModel.textField, "hello")
            viewModel.send()
            runCurrent()
            assertTrue(viewModel.state.value.isSending)
            viewModel.send()
            runCurrent()
            assertEquals(listOf("publish"), session.publishing.calls.map { it.substringBefore(' ') })
            answer.complete(Outcome.Success(published))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isSending)
        }

    @Test
    fun `keeps the draft and tells the reader when sending fails`() =
        runTest(dispatcher) {
            session.publishing.publish = { Outcome.Failure(SessionError.Server(status = 422, message = "Too long")) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            advanceUntilIdle()
            typeInto(viewModel.textField, "hello")
            viewModel.toggleSpoiler()
            typeInto(viewModel.spoilerField, "food")
            viewModel.send()
            advanceUntilIdle()
            val state = viewModel.state.value
            assertEquals(listOf("hello", "food", true), listOf(state.text, state.spoilerText, state.isSpoilerShown))
            assertFalse(state.isSending)
            assertEquals(emptyList(), events)
            assertEquals(SessionError.Server(status = 422, message = "Too long"), state.sendFailure)
            assertTrue(state.canSend())
        }

    @Test
    fun `does not send what cannot be sent`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()
            viewModel.send()
            advanceUntilIdle()
            assertEquals(emptyList(), session.publishing.calls)
        }
}
