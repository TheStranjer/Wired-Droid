package zone.thewired.droid.feature.timeline

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.TimelineKind
import kotlin.test.Test

/** What a screen reader hears for the label of a new post. */
private const val NEW_LABEL = "New since you last looked"

/** Which posts the timeline screen labels as new. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelineScreenNewLabelTest {
    /** Draws the screen and reports on a failure. */
    @get:Rule
    val compose = WiredComposeRule()

    /** Actions that do nothing: these tests only read the screen. */
    private val actions =
        TimelineActions(
            onSelectKind = {},
            onRefresh = {},
            onAction = { _, _ -> },
            onCompose = {},
            onShowNew = {},
            onScrobble = {},
        )

    /** Shows [post] on the timeline [kind], with the posts [seenBefore] seen before. */
    private fun show(
        kind: TimelineKind,
        seenBefore: Set<String>,
        post: Post = TimelineFixtures.post("1"),
    ) {
        val complete = LoadState.NotLoading(endOfPaginationReached = true)
        val data = PagingData.from(listOf(post), LoadStates(refresh = complete, prepend = complete, append = complete))
        compose.setContent {
            val items = flowOf(data).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                TimelineScreen(
                    state = TimelineUiState(kind = kind, seenBefore = seenBefore),
                    posts = items,
                    now = TimelineFixtures.now,
                    actions = actions,
                    snackbar = remember { SnackbarHostState() },
                )
            }
        }
    }

    @Test
    fun `labels a post on Connected that was not seen before`() {
        show(kind = TimelineKind.Connected, seenBefore = setOf("other"))
        compose.onNodeWithContentDescription(NEW_LABEL).assertIsDisplayed()
    }

    @Test
    fun `labels no post on Connected that the reader boosted`() {
        show(
            kind = TimelineKind.Connected,
            seenBefore = setOf("other"),
            post = TimelineFixtures.post("1").copy(isBoosted = true),
        )
        compose.onNodeWithContentDescription(NEW_LABEL).assertDoesNotExist()
    }

    @Test
    fun `labels no post on Home`() {
        show(kind = TimelineKind.Home, seenBefore = setOf("other"))
        compose.onNodeWithContentDescription(NEW_LABEL).assertDoesNotExist()
    }
}
