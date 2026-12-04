package zone.thewired.droid.feature.autoscrobble

import androidx.activity.ComponentDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val SPOTIFY = "com.spotify.music"
private const val YOUTUBE = "com.google.android.youtube"

/** When the pop-ups show over the app, and what the app tells about being in front. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// No wider than 320dp: above that, Robolectric lays a dialog that holds a text field out forever and Compose
// never goes idle (robolectric/robolectric#8460).
@Config(qualifiers = "w320dp-h900dp")
class ListenPromptHostTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val queue = AutoScrobbleTestDoubles.RecordingListenQueue()
    private val visibility = AppVisibility()
    private var isHosted by mutableStateOf(true)
    private var isPaused by mutableStateOf(false)
    private val names = mapOf(SPOTIFY to "Spotify", YOUTUBE to "YouTube")

    private fun show(contest: PlayerContest = AutoScrobbleTestDoubles.FakePlayerContest()) {
        val choiceViewModel =
            PlayerChoiceViewModel(contest = contest, labels = PlayerLabels(names::getValue), log = compose.log)
        val viewModel =
            ListenPromptViewModel(
                queue = queue,
                delivery = AutoScrobbleTestDoubles.delivery(queue, compose.log),
                accounts =
                    AutoScrobbleTestDoubles.FakeAccountRepository(listOf(AutoScrobbleTestDoubles.account("1"))),
                visibility = visibility,
                scope = CoroutineScope(UnconfinedTestDispatcher()),
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                if (isHosted) {
                    ListenPromptHost(isPaused = isPaused, viewModel = viewModel, choiceViewModel = choiceViewModel)
                }
            }
        }
    }

    @Test
    fun `shows nothing while paused`() {
        queue.listens.value = listOf(AutoScrobbleTestDoubles.listen("1"))
        isPaused = true
        show(AutoScrobbleTestDoubles.FakePlayerContest(listOf(SPOTIFY, YOUTUBE)))
        compose.onNodeWithText("> check this listen").assertDoesNotExist()
        compose.onNodeWithText("> which one counts?").assertDoesNotExist()

        isPaused = false

        compose.onNodeWithText("> check this listen").assertIsDisplayed()
    }

    @Test
    fun `back puts the shown listen off`() {
        queue.listens.value = listOf(AutoScrobbleTestDoubles.listen("1"))
        show()
        compose.onNodeWithText("> check this listen").assertIsDisplayed()

        compose.runOnUiThread {
            assertIs<ComponentDialog>(ShadowDialog.getLatestDialog()).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()

        compose.onNodeWithText("> check this listen").assertDoesNotExist()
        assertTrue(queue.confirmed.isEmpty())
        assertTrue(queue.discarded.isEmpty())
        assertTrue(queue.done.isEmpty())
    }

    @Test
    fun `asks which player when players compete`() {
        val contest = AutoScrobbleTestDoubles.FakePlayerContest(listOf(SPOTIFY, YOUTUBE))
        show(contest)
        compose.onNodeWithText("> which one counts?").assertIsDisplayed()

        compose.onNodeWithText("[Spotify]").performClick()
        compose.waitForIdle()

        assertEquals(listOf(SPOTIFY), contest.chosen)
    }

    @Test
    fun `shows the listen before the choice`() {
        queue.listens.value = listOf(AutoScrobbleTestDoubles.listen("1"))
        show(AutoScrobbleTestDoubles.FakePlayerContest(listOf(SPOTIFY, YOUTUBE)))

        compose.onNodeWithText("> check this listen").assertIsDisplayed()
        compose.onNodeWithText("> which one counts?").assertDoesNotExist()
    }

    @Test
    fun `shows the waiting listen until it is skipped`() {
        queue.listens.value = listOf(AutoScrobbleTestDoubles.listen("1"))
        show()
        compose.onNodeWithText("> check this listen").assertIsDisplayed()

        compose.onNodeWithText("[skip]").performClick()
        compose.waitUntil { queue.discarded == listOf("1") }

        compose.onNodeWithText("> check this listen").assertDoesNotExist()
    }

    @Test
    fun `shows nothing when nothing waits`() {
        show()

        compose.onNodeWithText("> check this listen").assertDoesNotExist()
    }

    @Test
    fun `says the app is in front while it is shown`() {
        show()
        compose.waitForIdle()
        assertTrue(visibility.visible.value)

        isHosted = false
        compose.waitForIdle()

        assertFalse(visibility.visible.value)
    }
}
