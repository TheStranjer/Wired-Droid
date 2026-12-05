package zone.thewired.droid.feature.notifications

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigation
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FollowRequestsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val author = SampleData.author("9").copy(displayName = "Lain", avatarUrl = null, emojis = emptyList())
    private val went = mutableListOf<String>()

    private val navigation =
        PostNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenProfile = { went += "profile $it" },
            onOpenMedia = { postId, index -> went += "media $postId $index" },
            onReply = { went += "reply $it" },
            onQuote = { went += "quote $it" },
            onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
            onOpenHashtag = { went += "hashtag $it" },
            onEdit = { went += "edit $it" },
        )

    private fun show() {
        session.notifications.followRequests = {
            Outcome.Success(Page(listOf(author), next = null, previous = null))
        }
        val viewModel =
            FollowRequestsViewModel(
                account = key.storageKey,
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                FollowRequestsRoute(
                    account = key.storageKey,
                    navigation = navigation,
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Lain", substring = true), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the accounts and accepts one`() {
        session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
        show()
        compose.onNodeWithContentDescription("accept").performClick()
        val call = "authorizeFollowRequest ${author.id}"
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { call in session.notifications.calls }
        compose.waitUntilAtLeastOneExists(hasText("accepted"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `opens the profile of a tapped account`() {
        show()
        compose.onNodeWithText("Lain", useUnmergedTree = true).performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("profile ${author.id}"), went)
    }

    @Test
    fun `says so when an answer fails`() {
        session.notifications.authorizeFollowRequest = { Outcome.Failure(SessionError.NotFound) }
        show()
        compose.onNodeWithContentDescription("accept").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work: not found"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("that did not work: not found").assertIsDisplayed()
    }
}

/** How long a test lets the view model and the pager do their work on their own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
