package zone.thewired.droid.feature.dms

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The draft of [ChatViewModel] and how the saved state keeps it. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatDraftTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        savedState: SavedStateHandle,
        log: LogSink = diagnostics.log,
    ): ChatViewModel {
        val sessions = SessionProvider { session }
        return ChatViewModel(
            account = key.storageKey,
            chatId = "c1",
            sessions = sessions,
            hub = StreamHub(sessions = sessions, scope = hubScope),
            savedState = savedState,
            log = log,
        )
    }

    /** Types [text] into the draft as the screen's field would, and lets the snapshot's observers see it. */
    private fun ChatViewModel.type(text: String) {
        draft.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    @Test
    fun `a draft comes back from the saved state`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel =
                newViewModel(
                    savedState = SavedStateHandle(mapOf("draft" to "half a thought")),
                    log = LogSink { _, _, message -> lines += message },
                )
            assertEquals("half a thought", viewModel.draft.text.toString())
            assertTrue(lines.contains("draft restored from saved state (14 chars)"))
        }

    @Test
    fun `typing is kept in the saved state`() =
        runTest(dispatcher) {
            val savedState = SavedStateHandle()
            val viewModel = newViewModel(savedState = savedState)
            viewModel.type("hi")
            runCurrent()
            assertEquals("hi", savedState.get<String>("draft"))
        }

    @Test
    fun `a sent message clears the saved draft`() =
        runTest(dispatcher) {
            val savedState = SavedStateHandle()
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Success(DmsFixtures.message(id = "m3")) }
            val viewModel = newViewModel(savedState = savedState)
            viewModel.type("hi")
            runCurrent()
            assertEquals("hi", savedState.get<String>("draft"))
            viewModel.send()
            advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            assertEquals("", savedState.get<String>("draft"))
        }

    @Test
    fun `a failed send keeps the saved draft`() =
        runTest(dispatcher) {
            val savedState = SavedStateHandle()
            session.directMessages.sendChatMessage = { _, _ -> Outcome.Failure(SessionError.Unauthorized) }
            val viewModel = newViewModel(savedState = savedState)
            viewModel.type("hi")
            viewModel.send()
            advanceUntilIdle()
            assertEquals("hi", savedState.get<String>("draft"))
        }
}
