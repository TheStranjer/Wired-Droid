package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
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
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationsHeaderTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun assertHeader(
        filter: NotificationFilter,
        header: String,
    ) {
        val ended = LoadState.NotLoading(endOfPaginationReached = true)
        val states = LoadStates(refresh = ended, prepend = ended, append = ended)
        compose.setContent {
            val items = flowOf(PagingData.from(emptyList<NotificationEntry>(), states)).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    NotificationsScreen(
                        items = items,
                        now = NotificationFixtures.now,
                        onAction = { _, _ -> },
                        onOpenAccount = {},
                        state = NotificationsUiState(filter = filter, filters = NotificationFilter.entries),
                    )
                }
            }
        }
        compose.onNodeWithText(header).assertIsDisplayed()
    }

    @Test
    fun `names the all filter`() = assertHeader(NotificationFilter.All, "> notifications")

    @Test
    fun `names the mentions filter`() = assertHeader(NotificationFilter.Mentions, "> notifications/mentions")

    @Test
    fun `names the boosts filter`() = assertHeader(NotificationFilter.Boosts, "> notifications/boosts")

    @Test
    fun `names the favourites filter`() = assertHeader(NotificationFilter.Favourites, "> notifications/favourites")

    @Test
    fun `names the follows filter`() = assertHeader(NotificationFilter.Follows, "> notifications/follows")

    @Test
    fun `names the polls filter`() = assertHeader(NotificationFilter.Polls, "> notifications/polls")

    @Test
    fun `names the reactions filter`() = assertHeader(NotificationFilter.Reactions, "> notifications/reactions")
}
