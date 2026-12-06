package zone.thewired.droid.feature.thread

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostAction
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThreadScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val performed = mutableListOf<Pair<String, PostAction>>()
    private var retries = 0
    private var refreshes = 0
    private var backs = 0

    private fun show(state: ThreadUiState) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                ThreadScreen(
                    state = state,
                    now = ThreadFixtures.now,
                    actions =
                        ThreadActions(
                            onAction = { post, action -> performed += post.id to action },
                            onRetry = { retries++ },
                            onRefresh = { refreshes++ },
                            onBack = { backs++ },
                        ),
                )
            }
        }
    }

    @Test
    fun `the back button leaves the thread`() {
        show(ThreadUiState.Loading)
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `shows a progress bar under the heading while loading`() {
        show(ThreadUiState.Loading)
        compose.onNodeWithText("> thread").assertIsDisplayed()
        compose.onNodeWithContentDescription("reply").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says why the thread failed and offers a retry`() {
        show(ThreadUiState.Failed(SessionError.NotFound))
        compose.onNodeWithText("> thread").assertIsDisplayed()
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `shows the focus and its replies`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread()))
        compose.onNodeWithText("> thread").assertIsDisplayed()
        compose.onNodeWithText("Hello focus").assertIsDisplayed()
        compose.onNodeWithText("Hello reply 4").assertIsDisplayed()
        compose.onNodeWithText("Hello nested 5").assertIsDisplayed()
        compose.onNodeWithText("Hello reply 6").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w360dp-h400dp")
    fun `starts scrolled to the focus with the ancestors above it`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread()))
        compose.onNodeWithText("Hello ancestor 1").assertDoesNotExist()
        compose.onNodeWithText("Hello ancestor 2").assertDoesNotExist()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Hello ancestor 1"))
        compose.onNodeWithText("Hello ancestor 1").assertIsDisplayed()
    }

    @Test
    fun `indents the replies that do not answer the focus`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread()))
        val direct = compose.onNodeWithText("Hello reply 4").getUnclippedBoundsInRoot().left
        val nested = compose.onNodeWithText("Hello nested 5").getUnclippedBoundsInRoot().left
        val other = compose.onNodeWithText("Hello reply 6").getUnclippedBoundsInRoot().left
        assertTrue(abs((nested - direct).value - INDENT_DP) < TOLERANCE, "nested at $nested, direct at $direct")
        assertEquals(direct, other)
    }

    @Test
    fun `passes an action together with its post`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread()))
        compose.onNodeWithText("Hello reply 6").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("6" to PostAction.OpenThread), performed)
    }

    @Test
    fun `has only the post card's reply action, which replies to the focus`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread()))
        compose.onNodeWithText("[reply]").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("reply 3").assertCountEquals(1)
        compose.onNodeWithContentDescription("reply 3").performClick()
        assertEquals<List<Pair<String, PostAction>>>(listOf("3" to PostAction.Reply), performed)
    }

    @Test
    fun `shows the details of the focus under it`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread()))
        compose.onNodeWithTag(DATE_TAG).assertIsDisplayed()
        val detailsVisibility =
            hasContentDescription("public") and
                hasAnySibling(hasContentDescription("3 replies")) and
                hasClickAction().not()
        compose.onNode(detailsVisibility).assertIsDisplayed()
        compose.onNodeWithContentDescription("3 replies").assertIsDisplayed()
    }

    @Test
    fun `opens who engaged with the focus`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread()))
        compose.onNodeWithContentDescription("103 favourites").performClick()
        assertEquals<List<Pair<String, PostAction>>>(
            listOf("3" to PostAction.OpenEngagement(kind = EngagementKind.Favourites)),
            performed,
        )
    }

    @Test
    fun `shows a failed refresh above the posts`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread(), refreshError = SessionError.NotFound))
        compose.onNodeWithText("couldn’t refresh: not found").assertIsDisplayed()
        compose.onNodeWithText("Hello focus").assertIsDisplayed()
        val banner = compose.onNodeWithText("couldn’t refresh: not found").getUnclippedBoundsInRoot().top
        val focus = compose.onNodeWithText("Hello focus").getUnclippedBoundsInRoot().top
        assertTrue(banner < focus, "banner at $banner, focus at $focus")
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, refreshes)
        assertEquals(0, retries)
    }

    @Test
    fun `draws a failed refresh`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread(), refreshError = SessionError.NotFound))
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `pulling down asks for a refresh`() {
        show(ThreadUiState.Loaded(ThreadFixtures.thread().copy(ancestors = emptyList())))
        compose.onRoot().performTouchInput { swipeDown(startY = top + PULL_START, endY = bottom) }
        compose.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun `collapses a reply a filter matches`() {
        val thread = ThreadFixtures.thread()
        val reply = thread.descendants.first().copy(filters = listOf(WARNING_FILTER))
        show(ThreadUiState.Loaded(thread.copy(descendants = listOf(reply))))
        compose.onNodeWithText("filtered: spoilers").assertIsDisplayed()
        compose.onNodeWithText("Hello reply 4").assertDoesNotExist()
    }

    @Test
    fun `hides an ancestor a hiding filter matches`() {
        val thread = ThreadFixtures.thread()
        val (first, second) = thread.ancestors
        val hidden = second.copy(filters = listOf(HIDING_FILTER))
        show(ThreadUiState.Loaded(thread.copy(ancestors = listOf(first, hidden))))
        compose.onNodeWithText("Hello ancestor 1").assertIsDisplayed()
        compose.onNodeWithText("Hello ancestor 2").assertDoesNotExist()
        compose.onNodeWithText("Hello focus").assertIsDisplayed()
    }

    @Test
    fun `always shows the opened post in full`() {
        val thread = ThreadFixtures.thread()
        val focus = thread.focus.copy(filters = listOf(WARNING_FILTER))
        show(ThreadUiState.Loaded(thread.copy(focus = focus)))
        compose.onNodeWithText("Hello focus").assertIsDisplayed()
        compose.onNodeWithText("filtered: spoilers").assertDoesNotExist()
    }
}

/** A filter of the reader's that collapses the posts it matches. */
private val WARNING_FILTER =
    PostFilter(
        id = "f1",
        title = "spoilers",
        action = FilterAction.Warn,
        contexts = setOf(FilterContext.Thread, FilterContext.Notifications),
    )

/** A filter of the reader's that hides the posts it matches. */
private val HIDING_FILTER =
    PostFilter(
        id = "f2",
        title = "politics",
        action = FilterAction.Hide,
        contexts = setOf(FilterContext.Thread, FilterContext.Notifications),
    )

/** How far a reply to a reply is indented, in dp. */
private const val INDENT_DP = 12f

/** How far an indent may be off, in dp, to allow for rounding to whole pixels. */
private const val TOLERANCE = 0.5f

/** How far below the top of the screen a pull starts, in pixels, to be clear of the heading. */
private const val PULL_START = 100f
