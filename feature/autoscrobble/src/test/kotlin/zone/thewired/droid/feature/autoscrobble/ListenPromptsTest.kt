package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the prompts post and which notifications they show and remove. */
@OptIn(ExperimentalCoroutinesApi::class)
class ListenPromptsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val queue = AutoScrobbleTestDoubles.RecordingListenQueue()
    private val visibility = AppVisibility()
    private val notifier = AutoScrobbleTestDoubles.RecordingNotifier()
    private val contest = AutoScrobbleTestDoubles.FakePlayerContest()
    private val players = listOf("com.spotify.music", "com.google.android.youtube")
    private val waiting = AutoScrobbleTestDoubles.listen("1")
    private val first = AutoScrobbleTestDoubles.account("1").key.storageKey
    private val second = AutoScrobbleTestDoubles.account("2").key.storageKey

    private fun TestScope.prompts(): ListenPrompts =
        ListenPrompts(
            queue = queue,
            delivery = AutoScrobbleTestDoubles.delivery(queue, diagnostics.log),
            visibility = visibility,
            contest = contest,
            notifier = notifier,
            scope = backgroundScope,
            log = diagnostics.log,
        )

    @Test
    fun `flushes and starts once`() =
        runTest {
            queue.add(waiting.copy(accounts = setOf(first, second), isConfirmed = true))
            val prompts = prompts()

            prompts.start()
            prompts.start()
            runCurrent()

            assertTrue(prompts.isStarted)
            assertEquals(listOf(waiting.id to first, waiting.id to second), queue.done)
            assertEquals(1, diagnostics.log.entries.count { it.message.startsWith("flush:") })
            assertTrue(notifier.shown.isEmpty())
        }

    @Test
    fun `notifies a waiting listen while the app is hidden`() =
        runTest {
            prompts().start()
            runCurrent()

            queue.add(waiting)
            runCurrent()

            assertEquals(listOf(waiting.id), notifier.shown)
        }

    @Test
    fun `does not notify while the app is visible, then does once hidden`() =
        runTest {
            visibility.update(isShown = true)
            queue.add(waiting)
            prompts().start()
            runCurrent()
            assertTrue(notifier.shown.isEmpty())

            visibility.update(isShown = false)
            runCurrent()

            assertEquals(listOf(waiting.id), notifier.shown)
        }

    @Test
    fun `removes the notification once the listen is handled`() =
        runTest {
            queue.add(waiting)
            prompts().start()
            runCurrent()

            queue.discard(waiting.id)
            runCurrent()

            assertEquals(listOf(waiting.id), notifier.cancelled)
        }

    @Test
    fun `shows each listen once`() =
        runTest {
            val other = AutoScrobbleTestDoubles.listen("2")
            queue.add(waiting)
            prompts().start()
            runCurrent()

            queue.add(other)
            runCurrent()

            assertEquals(listOf(waiting.id, other.id), notifier.shown)
            assertTrue(notifier.cancelled.isEmpty())
        }

    @Test
    fun `notifies a contest while hidden`() =
        runTest {
            prompts().start()
            runCurrent()

            contest.contested.value = players
            runCurrent()
            contest.contested.value = players.reversed()
            runCurrent()

            assertEquals(1, notifier.choices.count { it })
            assertTrue(diagnostics.log.entries.any { it.message == "choice notification shown=true" })
        }

    @Test
    fun `removes it once picked or visible`() =
        runTest {
            contest.contested.value = players
            prompts().start()
            runCurrent()

            contest.contested.value = emptyList()
            runCurrent()
            contest.contested.value = players
            runCurrent()
            visibility.update(isShown = true)
            runCurrent()

            assertEquals(listOf(true, false, true, false), notifier.choices)
        }
}
