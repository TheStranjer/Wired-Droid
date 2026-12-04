package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.lists.ListsFixtures.ada
import zone.thewired.droid.feature.lists.ListsFixtures.bob
import zone.thewired.droid.feature.lists.ListsFixtures.carol
import zone.thewired.droid.feature.lists.ListsFixtures.friends
import zone.thewired.droid.feature.lists.ListsFixtures.music
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListsScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var theme by mutableStateOf(ThemeName.Wired)

    private val listsActions =
        ListsActions(
            onBack = {},
            onOpen = {},
            onCreate = {},
            onRename = { _, _ -> },
            onDelete = {},
            onRetry = {},
            onDismissError = {},
        )

    private fun showLists(state: ListsUiState) {
        compose.setContent {
            WiredTheme(theme) {
                ListsScreen(
                    state = state,
                    newTitle = TextFieldState(),
                    actions = listsActions,
                    account = "@lain@wired.example",
                )
            }
        }
    }

    @Test
    fun `draws the lists in every theme`() {
        showLists(ListsUiState(isLoading = false, lists = listOf(friends, music)))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ListsScreen_${next.name}.png")
        }
    }

    @Test
    fun `draws the empty lists screen`() {
        showLists(ListsUiState(isLoading = false))
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the members screen`() {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val data = PagingData.from(listOf(ada, bob), sourceLoadStates = LoadStates(done, done, done))
        val actions =
            ListMembersActions(
                onBack = {},
                onSearch = {},
                onAdd = {},
                onRemove = {},
                onOpenProfile = {},
                onDismissError = {},
            )
        compose.setContent {
            val members = flowOf(data).collectAsLazyPagingItems()
            WiredTheme {
                ListMembersScreen(
                    title = "friends",
                    state = ListMembersUiState(suggestions = listOf(carol)),
                    query = TextFieldState(),
                    members = members,
                    actions = actions,
                )
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
