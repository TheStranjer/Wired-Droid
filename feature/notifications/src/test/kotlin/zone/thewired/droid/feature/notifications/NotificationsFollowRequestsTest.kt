package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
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
import zone.thewired.droid.core.model.NotificationType
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationsFollowRequestsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var followRequestOpens = 0

    /** Shows the notifications of one follow, with every filter offered and [filter] chosen. */
    private fun show(filter: NotificationFilter) {
        val follow = NotificationFixtures.notification(NotificationType.Follow, post = null)
        val loaded = LoadState.NotLoading(endOfPaginationReached = true)
        val loadStates = LoadStates(refresh = loaded, prepend = loaded, append = loaded)
        compose.setContent {
            val items = flowOf(PagingData.from(listOf(follow.asEntry()), loadStates)).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    NotificationsScreen(
                        items = items,
                        now = NotificationFixtures.now,
                        onAction = { _, _ -> },
                        onOpenAccount = {},
                        filters = FilterChoices(NotificationFilter.entries),
                        filter = filter,
                        onOpenFollowRequests = { followRequestOpens++ },
                    )
                }
            }
        }
    }

    @Test
    fun `the follows filter offers the waiting requests`() {
        show(NotificationFilter.Follows)
        compose.onNodeWithContentDescription("waiting follow requests").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("waiting follow requests").performClick()
        assertEquals(1, followRequestOpens)
    }

    @Test
    fun `other filters offer no waiting requests`() {
        show(NotificationFilter.All)
        compose.onNodeWithContentDescription("waiting follow requests").assertDoesNotExist()
    }
}
