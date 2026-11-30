package zone.thewired.droid.feature.compose

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostDraft
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComposeRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val drafts = mutableListOf<PostDraft>()
    private val went = mutableListOf<String>()

    private fun show(replyToId: String? = null) {
        session.publishing.publish = { draft ->
            drafts += draft
            Outcome.Success(SampleData.post("99"))
        }
        val viewModel =
            ComposeViewModel(
                account = key.storageKey,
                replyToId = replyToId,
                sessions = SessionProvider { session },
                accounts = ComposeTestDoubles.FakeAccountRepository(listOf(ComposeTestDoubles.account())),
            )
        compose.setContent {
            WiredTheme {
                ComposeRoute(
                    account = key.storageKey,
                    replyToId = replyToId,
                    onFinish = { went += "sent" },
                    onClose = { went += "close" },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
    }

    @Test
    fun `sends what was typed and reports it`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.onNodeWithContentDescription("send").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { went.isNotEmpty() }
        assertEquals(listOf("sent"), went)
        assertEquals(listOf(PostDraft(text = "Hello world", visibility = Visibility.Public)), drafts)
    }

    @Test
    fun `says so when the post could not be sent`() {
        show()
        session.publishing.publish = { Outcome.Failure(SessionError.NotFound) }
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.onNodeWithContentDescription("send").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Hello world").assertIsDisplayed()
        assertEquals(emptyList(), went)
    }

    @Test
    fun `closes without sending`() {
        show()
        compose.onNodeWithContentDescription("close").performClick()
        assertEquals(listOf("close"), went)
        assertEquals(emptyList(), drafts)
    }

    @Test
    fun `shows the post being answered with the handles to answer`() {
        val thread = PostThread(ancestors = emptyList(), focus = target(), descendants = emptyList())
        session.timelines.thread = { Outcome.Success(thread) }
        show(replyToId = "7")
        compose.waitUntilAtLeastOneExists(hasText("Hello target"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> reply").assertIsDisplayed()
        compose.onNode(hasSetTextAction() and hasText("@lain@wired.example", substring = true)).assertIsDisplayed()
    }
}

/** How long a test lets the view model do its work on its own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
