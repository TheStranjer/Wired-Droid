package zone.thewired.droid.feature.media

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val factory = MediaFixtures.RecordingPlayerFactory()
    private val opened = mutableListOf<String>()
    private var closes = 0
    private var retries = 0

    private fun show(
        state: MediaUiState,
        isUriOpenable: Boolean = true,
    ) {
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    require(isUriOpenable) { "Nothing opens $uri" }
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WiredTheme(ThemeName.Wired) {
                    MediaScreen(
                        state = state,
                        onClose = { closes++ },
                        onRetry = { retries++ },
                        accountHandle = "@me@example.social",
                        playerFactory = factory,
                    )
                }
            }
        }
    }

    private fun loaded(
        vararg types: MediaType,
        initialIndex: Int = 0,
    ) = MediaUiState.Loaded(
        media = types.mapIndexed { index, type -> MediaFixtures.attachment("${index + 1}", type) },
        initialIndex = initialIndex,
    )

    @Test
    fun `shows that the post is loading`() {
        show(MediaUiState.Loading)
        compose.onNodeWithText("loading…").assertIsDisplayed()
        compose.onNodeWithContentDescription("back").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says that the media failed to load and retries on request`() {
        show(MediaUiState.Failed(SessionError.NotFound))
        compose.onNodeWithText("couldn’t load the media").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `shows an image with its description and position`() {
        show(loaded(MediaType.Image))
        compose.onNodeWithContentDescription("A sample picture").assertExists()
        compose.onNodeWithText("A sample picture").assertIsDisplayed()
        compose.onNodeWithText("> media 1/1").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says so when an image has no description`() {
        show(MediaUiState.Loaded(listOf(MediaFixtures.attachment(description = null)), initialIndex = 0))
        compose.onNodeWithText("no description").assertIsDisplayed()
    }

    @Test
    fun `shows a video with a play button and no player before it is pressed`() {
        show(loaded(MediaType.Video))
        compose.onNodeWithContentDescription("play").assertIsDisplayed()
        assertEquals(emptyList(), factory.players)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `asks for a player and plays the video when play is pressed`() {
        show(loaded(MediaType.Video))
        compose.onNodeWithContentDescription("play").performClick()
        compose.waitForIdle()
        val player = factory.players.single()
        assertEquals(listOf("item https://example.com/media/1", "prepare", "play"), player.calls)
        compose.onNodeWithContentDescription("play").assertDoesNotExist()
    }

    @Test
    fun `loops a clip without sound once it starts`() {
        show(loaded(MediaType.Gifv))
        compose.onNodeWithContentDescription("play").performClick()
        compose.waitForIdle()
        val expected = listOf("item https://example.com/media/1", "repeat 1", "volume 0.0", "prepare", "play")
        assertEquals(expected, factory.players.single().calls)
    }

    @Test
    fun `plays a sound that has no preview`() {
        show(MediaUiState.Loaded(listOf(MediaFixtures.attachment(type = MediaType.Audio, previewUrl = null)), 0))
        compose.onNodeWithContentDescription("play").performClick()
        compose.waitForIdle()
        assertEquals(1, factory.players.size)
    }

    @Test
    fun `says that an unknown file cannot be shown and opens it in the browser`() {
        show(loaded(MediaType.Unknown))
        compose.onNodeWithText("can’t show this here").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("open in browser").performClick()
        assertEquals(listOf("https://example.com/media/1"), opened)
        compose.onNodeWithText("nothing here can open that address").assertDoesNotExist()
    }

    @Test
    fun `says so when nothing can open an unknown file`() {
        show(loaded(MediaType.Unknown), isUriOpenable = false)
        compose.onNodeWithContentDescription("open in browser").performClick()
        compose.onNodeWithText("nothing here can open that address").assertIsDisplayed()
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `starts at the given page and follows swipes in the position`() {
        show(loaded(MediaType.Unknown, MediaType.Unknown, MediaType.Unknown, initialIndex = 1))
        compose.onNodeWithText("> media 2/3").assertIsDisplayed()
        compose.onNodeWithTag(MEDIA_PAGER_TAG).performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("> media 3/3").assertIsDisplayed()
    }

    private fun plainHttp(
        id: String,
        description: String = "A sample picture",
    ) = MediaFixtures.attachment(id = id, description = description).copy(url = "http://example.com/media/$id")

    private fun awaitRefusal() {
        compose.waitUntilAtLeastOneExists(hasText(REFUSAL), timeoutMillis = WAIT_MILLIS)
    }

    private fun awaitNoRefusal() {
        compose.mainClock.advanceTimeBy(WAIT_MILLIS)
        compose.waitUntilDoesNotExist(hasText(REFUSAL), timeoutMillis = WAIT_MILLIS)
    }

    private fun copiedText(): String? =
        ApplicationProvider
            .getApplicationContext<Context>()
            .getSystemService(ClipboardManager::class.java)
            .primaryClip
            ?.getItemAt(0)
            ?.text
            ?.toString()

    @Test
    fun `saves from the header button and reports a refusal`() {
        show(MediaUiState.Loaded(listOf(plainHttp("1")), initialIndex = 0))
        compose.onNodeWithContentDescription("save").assertIsDisplayed().performClick()
        awaitRefusal()
    }

    @Test
    fun `saves and shares from the menu`() {
        show(MediaUiState.Loaded(listOf(plainHttp("1")), initialIndex = 0))
        compose.onNodeWithContentDescription("more").performClick()
        compose.onNodeWithText("save").performClick()
        awaitRefusal()
        compose.onNodeWithText("copy link").assertDoesNotExist()
        awaitNoRefusal()
        compose.onNodeWithContentDescription("more").performClick()
        compose.onNodeWithText("share").performClick()
        awaitRefusal()
    }

    @Test
    fun `opens the menu from the more button`() {
        show(loaded(MediaType.Image))
        compose.onNodeWithText("copy link").assertDoesNotExist()
        compose.onNodeWithContentDescription("more").performClick()
        compose.onNodeWithText("copy link").assertIsDisplayed()
    }

    @Test
    fun `opens the same menu on a long press of the picture`() {
        show(loaded(MediaType.Image))
        compose.onNodeWithTag(MEDIA_PAGER_TAG).performTouchInput { longClick() }
        compose.onNodeWithText("copy link").assertIsDisplayed()
    }

    @Test
    fun `acts on the attachment that was swiped to`() {
        val media = listOf(plainHttp("1", description = "first"), plainHttp("2", description = "second"))
        show(MediaUiState.Loaded(media, initialIndex = 0))
        compose.onNodeWithContentDescription("save").performClick()
        awaitRefusal()
        awaitNoRefusal()
        compose.onNodeWithTag(MEDIA_PAGER_TAG).performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("> media 2/2").assertIsDisplayed()
        compose.onNodeWithContentDescription("save").performClick()
        awaitRefusal()
        compose.onNodeWithContentDescription("more").performClick()
        compose.onNodeWithText("copy link").performClick()
        compose.waitForIdle()
        assertEquals("http://example.com/media/2", copiedText())
    }

    @Test
    fun `shows the active account and goes back`() {
        show(loaded(MediaType.Unknown, MediaType.Unknown, MediaType.Unknown, MediaType.Unknown, initialIndex = 1))
        compose.onNodeWithText("> media 2/4").assertIsDisplayed()
        compose.onNodeWithText("@me@example.social").assertIsDisplayed()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, closes)
    }
}

/** What the snackbar says when a file is not downloaded. */
private const val REFUSAL = "couldn’t download this file"

/** How long a test waits for the snackbar to come or go before it gives up. */
private const val WAIT_MILLIS = 10_000L
