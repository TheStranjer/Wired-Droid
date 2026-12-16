package zone.thewired.droid.feature.thread

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EngagementScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val opened = mutableListOf<String>()
    private var retries = 0
    private var moreRequests = 0
    private var refreshes = 0
    private var backs = 0
    private var kind by mutableStateOf(EngagementKind.Favourites)

    private val alice = account(id = "1", name = "Alice")
    private val bob = account(id = "2", name = "Bob")
    private val carol = account(id = "3", name = "Carol")
    private val progress = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
    private val headingMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private fun account(
        id: String,
        name: String,
    ): Author = SampleData.author(id).copy(displayName = name, avatarUrl = null, emojis = emptyList())

    private fun loaded(
        hasMore: Boolean = false,
        isLoadingMore: Boolean = false,
        moreError: SessionError? = null,
        refreshError: SessionError? = null,
    ) = EngagementUiState.Loaded(
        groups = listOf(EngagementGroup(reaction = null, accounts = listOf(alice, bob))),
        hasMore = hasMore,
        isLoadingMore = isLoadingMore,
        moreError = moreError,
        refreshError = refreshError,
    )

    private fun show(state: EngagementUiState) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                EngagementScreen(
                    state = state,
                    kind = kind,
                    actions =
                        EngagementActions(
                            onOpenProfile = { opened += it },
                            onRetry = { retries++ },
                            onLoadMore = { moreRequests++ },
                            onRefresh = { refreshes++ },
                            onBack = { backs++ },
                        ),
                )
            }
        }
    }

    @Test
    fun `the back button leaves the list`() {
        show(loaded())
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `shows a progress bar under the heading while loading`() {
        show(EngagementUiState.Loading)
        compose.onNodeWithText("> favourited by").assertIsDisplayed()
        compose.onNode(progress).assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says why the list failed and offers a retry`() {
        show(EngagementUiState.Failed(SessionError.NotFound))
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `shows the accounts and opens the one that was tapped`() {
        show(loaded())
        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.onNodeWithText("Bob").assertIsDisplayed()
        compose.onNodeWithText("[more]").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithText("Bob").performClick()
        assertEquals(listOf("2"), opened)
    }

    @Test
    fun `puts a heading per emoji above its accounts`() {
        val fire = Reaction(emoji = "🔥", url = null, count = 2, isMine = true)
        val cat = Reaction(emoji = "blobcat", url = "https://wired.test/blobcat.png", count = 1, isMine = false)
        val groups =
            listOf(
                EngagementGroup(reaction = fire, accounts = listOf(alice, bob)),
                EngagementGroup(reaction = cat, accounts = listOf(carol)),
            )
        kind = EngagementKind.Reactions
        show(EngagementUiState.Loaded(groups = groups, hasMore = false))
        compose.onNodeWithText("> reactions").assertIsDisplayed()
        compose.onNodeWithContentDescription("🔥, 2").assertIsDisplayed().assert(headingMatcher)
        compose.onNodeWithContentDescription("blobcat, 1").assertIsDisplayed().assert(headingMatcher)
        compose.onNodeWithText("blobcat", substring = true).assertDoesNotExist()
        val fireTop = compose.onNodeWithContentDescription("🔥, 2").getUnclippedBoundsInRoot().top
        val aliceTop = compose.onNodeWithText("Alice").getUnclippedBoundsInRoot().top
        val catTop = compose.onNodeWithContentDescription("blobcat, 1").getUnclippedBoundsInRoot().top
        val carolTop = compose.onNodeWithText("Carol").getUnclippedBoundsInRoot().top
        assertTrue(fireTop < aliceTop && aliceTop < catTop && catTop < carolTop)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `names a remote emoji heading without its host`() {
        val remote = Reaction(emoji = "foxtan@poster.place", url = "https://p/f.png", count = 1, isMine = false)
        val groups = listOf(EngagementGroup(reaction = remote, accounts = listOf(carol)))
        kind = EngagementKind.Reactions
        show(EngagementUiState.Loaded(groups = groups, hasMore = false))
        compose.onNodeWithContentDescription("foxtan, 1").assertIsDisplayed().assert(headingMatcher)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says so when nobody is in any group`() {
        val groups = listOf(EngagementGroup(reaction = null, accounts = emptyList()))
        show(EngagementUiState.Loaded(groups = groups, hasMore = false))
        compose.onNodeWithText("nobody yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `offers more when there is another page`() {
        show(loaded(hasMore = true))
        compose.onNodeWithText("[more]").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithText("[more]").performClick()
        assertEquals(1, moreRequests)
    }

    @Test
    fun `shows progress while the next page is on its way`() {
        show(loaded(hasMore = true, isLoadingMore = true))
        compose.onNode(progress).assertIsDisplayed()
        compose.onNodeWithText("[more]").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `offers a retry when the next page failed`() {
        show(loaded(hasMore = true, moreError = SessionError.NotFound))
        compose.onNodeWithText("couldn’t load: not found").assertIsDisplayed()
        compose.onNodeWithText("[more]").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, moreRequests)
        assertEquals(0, retries)
    }

    @Test
    fun `shows a failed refresh above the accounts`() {
        show(loaded(refreshError = SessionError.NotFound))
        val banner = compose.onNodeWithText("couldn’t refresh: not found")
        banner.assertIsDisplayed()
        val aliceTop = compose.onNodeWithText("Alice").getUnclippedBoundsInRoot().top
        assertTrue(banner.getUnclippedBoundsInRoot().top < aliceTop)
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, refreshes)
        assertEquals(0, retries)
    }

    @Test
    fun `pulling down asks for a refresh`() {
        show(loaded())
        pullDown()
        assertEquals(1, refreshes)
    }

    @Test
    fun `pulling down an empty list asks for a refresh`() {
        val groups = listOf(EngagementGroup(reaction = null, accounts = emptyList()))
        show(EngagementUiState.Loaded(groups = groups, hasMore = false))
        pullDown()
        assertEquals(1, refreshes)
    }

    private fun pullDown() {
        compose.onRoot().performTouchInput { swipeDown(startY = top + PULL_START, endY = bottom) }
        compose.waitForIdle()
    }

    @Test
    fun `titles each kind of list`() {
        show(EngagementUiState.Loading)
        val titles =
            mapOf(
                EngagementKind.Favourites to "> favourited by",
                EngagementKind.Boosts to "> boosted by",
                EngagementKind.Quotes to "> quoted by",
                EngagementKind.Reactions to "> reactions",
            )
        titles.forEach { (shown, title) ->
            kind = shown
            compose.onAllNodesWithText(title).assertCountEquals(1)
        }
    }
}

/** How far below the top of the screen a pull starts, in pixels, to be clear of the heading. */
private const val PULL_START = 100f
