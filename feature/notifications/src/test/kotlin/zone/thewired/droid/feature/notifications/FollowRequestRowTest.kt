package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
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
import zone.thewired.droid.core.model.NotificationType
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FollowRequestRowTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val request = NotificationFixtures.notification(NotificationType.FollowRequest, post = null)
    private val answered = mutableListOf<Pair<Author, FollowAnswer>>()
    private val opened = mutableListOf<Author>()

    private fun show(
        type: NotificationType = NotificationType.FollowRequest,
        followAnswers: Map<String, FollowAnswer> = emptyMap(),
    ) {
        val entry = NotificationFixtures.notification(type, post = null).asEntry()
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        val loaded = LoadStates(refresh = done, prepend = done, append = done)
        compose.setContent {
            val items = flowOf(PagingData.from(listOf(entry), loaded)).collectAsLazyPagingItems()
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    NotificationsScreen(
                        items = items,
                        now = NotificationFixtures.now,
                        onAction = { _, _ -> },
                        onOpenAccount = { opened += it },
                        state = NotificationsUiState(followAnswers = followAnswers),
                        onAnswerFollowRequest = { author, answer -> answered += author to answer },
                    )
                }
            }
        }
    }

    @Test
    fun `a follow request offers to accept or reject it`() {
        show()
        compose.onNodeWithText("[accept]").assertIsDisplayed()
        compose.onNodeWithText("[reject]").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `tapping accept or reject answers the request`() {
        show()
        compose.onNodeWithContentDescription("accept").performClick()
        compose.onNodeWithContentDescription("reject").performClick()
        assertEquals(
            listOf(request.account to FollowAnswer.Accepted, request.account to FollowAnswer.Rejected),
            answered,
        )
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `an accepted follow request says so`() {
        show(followAnswers = mapOf(request.account.id to FollowAnswer.Accepted))
        compose.onNodeWithText("accepted").assertIsDisplayed()
        compose.onNodeWithContentDescription("accept").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `a rejected follow request says so`() {
        show(followAnswers = mapOf(request.account.id to FollowAnswer.Rejected))
        compose.onNodeWithText("rejected").assertIsDisplayed()
        compose.onNodeWithContentDescription("reject").assertDoesNotExist()
    }

    @Test
    fun `a follow offers no answer`() {
        show(type = NotificationType.Follow)
        compose.onNodeWithContentDescription("accept").assertDoesNotExist()
        compose.onNodeWithContentDescription("reject").assertDoesNotExist()
    }
}
