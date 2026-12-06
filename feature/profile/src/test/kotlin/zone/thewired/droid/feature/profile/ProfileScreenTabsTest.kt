package zone.thewired.droid.feature.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tabs under the header of the profile screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileScreenTabsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<AccountPostsFilter>()

    private val actions =
        ProfileActions(
            onToggleFollow = {},
            onToggleMute = {},
            onToggleBlock = {},
            onEditProfile = {},
            onMessage = {},
            onMention = {},
            onOpenListens = {},
            onOpenFollowList = {},
            onAction = { _, _ -> },
            onRetry = {},
            onRefresh = {},
            onSelectFilter = { picked += it },
            onLinkClick = {},
        )

    private val loaded =
        ProfileHeaderState.Loaded(
            profile = ProfileFixtures.profile(),
            relationship = ProfileFixtures.relationship(),
            isSelf = false,
            isFollowBusy = false,
        )

    private fun show(header: ProfileHeaderState) {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val states = LoadStates(refresh = done, prepend = done, append = done)
        compose.setContent {
            val items = flowOf(PagingData.from(emptyList<Post>(), states)).collectAsLazyPagingItems()
            val snackbar = remember { SnackbarHostState() }
            WiredTheme {
                ProfileScreen(
                    header = header,
                    posts = items,
                    now = ProfileFixtures.now,
                    actions = actions,
                    snackbar = snackbar,
                    filter = AccountPostsFilter.Media,
                )
            }
        }
    }

    @Test
    fun `shows the tabs once the profile is loaded`() {
        show(loaded)
        compose.onNodeWithContentDescription("media").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithContentDescription("pinned").performScrollTo().performClick()
        assertEquals(listOf(AccountPostsFilter.Pinned), picked)
    }

    @Test
    fun `hides the tabs while the profile loads`() {
        show(ProfileHeaderState.Loading)
        compose.onNodeWithText("loading…").assertIsDisplayed()
        compose.onNodeWithContentDescription("pinned").assertDoesNotExist()
    }
}
