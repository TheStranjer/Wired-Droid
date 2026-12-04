package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onRoot
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostListScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val posts =
        listOf(
            PostFixtures.post().copy(id = "p1", content = "<p>First body</p>"),
            PostFixtures.boosted().copy(id = "p2", content = "<p>Second body</p>"),
        )

    private fun capture(
        items: List<Post>,
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        append: LoadState = LoadState.NotLoading(endOfPaginationReached = true),
    ) {
        val states =
            LoadStates(
                refresh = refresh,
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = append,
            )
        compose.setContent {
            val lazyItems = flowOf(PagingData.from(items, states)).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    PostList(
                        posts = lazyItems,
                        now = PostFixtures.now,
                        onAction = { _, _ -> },
                        header = { Text("> header", color = WiredTheme.colors.accent) },
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws posts`() = capture(posts)

    @Test
    fun `draws an empty list`() = capture(emptyList())

    @Test
    fun `draws a failed first load`() =
        capture(emptyList(), refresh = LoadState.Error(SessionErrorException(SessionError.NotFound)))

    @Test
    fun `draws a failed refresh over posts`() =
        capture(posts, refresh = LoadState.Error(SessionErrorException(SessionError.Network(detail = "down"))))

    @Test
    fun `draws a loading first page`() = capture(emptyList(), refresh = LoadState.Loading)

    @Test
    fun `draws a loading next page`() = capture(posts, append = LoadState.Loading)

    @Test
    fun `draws a failed next page`() =
        capture(posts, append = LoadState.Error(SessionErrorException(SessionError.Network(detail = "down"))))
}
