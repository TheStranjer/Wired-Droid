package zone.thewired.droid.feature.media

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
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private var closes = 0

    private fun show(index: Int = 1) {
        val media =
            listOf(MediaType.Unknown, MediaType.Unknown).mapIndexed { i, type ->
                MediaFixtures.attachment("${i + 1}", type)
            }
        val focus = SampleData.post("7").copy(media = media)
        session.timelines.thread = { Outcome.Success(PostThread(emptyList(), focus, emptyList())) }
        val viewModel =
            MediaViewModel(
                account = key.storageKey,
                postId = "7",
                initialIndex = index,
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                MediaRoute(
                    account = key.storageKey,
                    postId = "7",
                    index = index,
                    onClose = { closes++ },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("can’t show this here"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `opens the viewer at the attachment that was asked for`() {
        show(index = 1)
        compose.onNodeWithText("2/2").assertIsDisplayed()
    }

    @Test
    fun `closes through the callback`() {
        show()
        compose.onNodeWithContentDescription("close").performClick()
        assertEquals(1, closes)
    }

    @Test
    fun `retries a failed load`() {
        session.timelines.thread = { Outcome.Failure(SessionError.Network("down")) }
        val viewModel =
            MediaViewModel(
                account = key.storageKey,
                postId = "7",
                initialIndex = 0,
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                MediaRoute(
                    account = key.storageKey,
                    postId = "7",
                    index = 0,
                    onClose = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("couldn’t load the media"), timeoutMillis = WAIT_MILLIS)
        val focus = SampleData.post("7").copy(media = listOf(MediaFixtures.attachment(type = MediaType.Unknown)))
        session.timelines.thread = { Outcome.Success(PostThread(emptyList(), focus, emptyList())) }
        compose.onNodeWithContentDescription("retry").performClick()
        compose.waitUntilAtLeastOneExists(hasText("can’t show this here"), timeoutMillis = WAIT_MILLIS)
    }
}

/** How long a test lets the view model load on its own thread before it gives up. */
private const val WAIT_MILLIS = 10_000L
