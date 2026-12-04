package zone.thewired.droid.feature.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MediaViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val media = listOf("1", "2", "3").map { MediaFixtures.attachment(it) }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        answerWith(media)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun answerWith(attachments: List<MediaAttachment>) {
        val focus = SampleData.post("7").copy(media = attachments)
        session.timelines.post = { Outcome.Success(focus) }
    }

    private fun newViewModel(
        initialIndex: Int = 1,
        account: String = key.storageKey,
        sessions: SessionProvider = SessionProvider { session },
    ) = MediaViewModel(
        account = account,
        postId = "7",
        initialIndex = initialIndex,
        sessions = sessions,
        log = diagnostics.log,
    )

    @Test
    fun `starts out loading`() =
        runTest(dispatcher) {
            assertEquals(MediaUiState.Loading, newViewModel().state.value)
        }

    @Test
    fun `loads the media of the post and starts at the given index`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(initialIndex = 2)
            runCurrent()
            assertEquals(MediaUiState.Loaded(media, initialIndex = 2), viewModel.state.value)
            assertEquals(listOf("post 7"), session.timelines.calls)
        }

    @Test
    fun `asks only for the post, not its thread`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(MediaUiState.Loaded(media, initialIndex = 1), viewModel.state.value)
            assertEquals(emptyList(), session.timelines.calls.filter { it.startsWith("thread") })
        }

    @Test
    fun `keeps the start index inside the media`() =
        runTest(dispatcher) {
            val tooFar = newViewModel(initialIndex = 9)
            val negative = newViewModel(initialIndex = -4)
            runCurrent()
            assertEquals(MediaUiState.Loaded(media, initialIndex = 2), tooFar.state.value)
            assertEquals(MediaUiState.Loaded(media, initialIndex = 0), negative.state.value)
        }

    @Test
    fun `fails with the error the session answers`() =
        runTest(dispatcher) {
            session.timelines.post = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(MediaUiState.Failed(SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `fails as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(MediaUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `fails as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            runCurrent()
            assertEquals(MediaUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
        }

    @Test
    fun `fails as not found when the post has no media`() =
        runTest(dispatcher) {
            answerWith(emptyList())
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(MediaUiState.Failed(SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `retries after a failure and shows the media when it works`() =
        runTest(dispatcher) {
            session.timelines.post = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(MediaUiState.Failed(SessionError.Network("down")), viewModel.state.value)
            answerWith(media)
            viewModel.retry()
            assertEquals(MediaUiState.Loading, viewModel.state.value)
            runCurrent()
            assertEquals(MediaUiState.Loaded(media, initialIndex = 1), viewModel.state.value)
            assertEquals(listOf("post 7", "post 7"), session.timelines.calls)
        }

    @Test
    fun `does not load again on retry unless it failed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.retry()
            runCurrent()
            viewModel.retry()
            runCurrent()
            assertEquals(listOf("post 7"), session.timelines.calls)
        }
}
