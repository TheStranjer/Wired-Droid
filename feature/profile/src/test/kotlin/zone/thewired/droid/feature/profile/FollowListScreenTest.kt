package zone.thewired.droid.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FollowListScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val opened = mutableListOf<String>()
    private var theme by mutableStateOf(ThemeName.Wired)

    private val accounts = listOf(account("2", "Alice"), account("3", "Bob"))

    private fun account(
        id: String,
        name: String,
    ): Author = SampleData.author(id).copy(displayName = name, avatarUrl = null, emojis = emptyList())

    private fun show(
        kind: FollowListKind = FollowListKind.Followers,
        shown: List<Author> = accounts,
    ) {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val data = PagingData.from(shown, sourceLoadStates = LoadStates(done, done, done))
        compose.setContent {
            val items = flowOf(data).collectAsLazyPagingItems()
            WiredTheme(theme) {
                FollowListScreen(kind = kind, accounts = items, onOpenAccount = { opened += it })
            }
        }
    }

    @Test
    fun `shows the heading and the accounts`() {
        show()
        compose.onNodeWithText("> followers").assertIsDisplayed()
        compose.onNodeWithText("Alice").assertIsDisplayed()
        compose.onNodeWithText("Bob").assertIsDisplayed()
        compose.onNodeWithText("nobody here yet").assertDoesNotExist()
    }

    @Test
    fun `opens the tapped account`() {
        show()
        compose.onNodeWithText("Bob").performClick()
        assertEquals(listOf("3"), opened)
    }

    @Test
    fun `says when the list is empty`() {
        show(shown = emptyList())
        compose.onNodeWithText("nobody here yet").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `the following list has its own heading`() {
        show(kind = FollowListKind.Following)
        compose.onNodeWithText("> following").assertIsDisplayed()
    }

    @Test
    fun `draws the list in every theme`() {
        show()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/FollowListScreen_${next.name}.png")
        }
    }
}
