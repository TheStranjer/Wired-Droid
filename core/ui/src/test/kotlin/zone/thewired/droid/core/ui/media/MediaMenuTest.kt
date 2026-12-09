package zone.thewired.droid.core.ui.media

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the menu of what to do with an attachment's file. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaMenuTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val media =
        MediaAttachment(
            id = "m1",
            type = MediaType.Image,
            url = "https://x.test/full.png",
            previewUrl = "https://x.test/small.png",
            description = null,
            blurhash = null,
            width = null,
            height = null,
        )
    private val calls = mutableListOf<String>()
    private var clipboard: ClipboardManager? = null
    private var isOpenable = true

    private val uriHandler =
        object : UriHandler {
            override fun openUri(uri: String) {
                require(isOpenable) { "Nothing opens $uri" }
                calls += "open $uri"
            }
        }

    private fun show(isOpen: Boolean = true) {
        compose.setContent {
            clipboard = LocalContext.current.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WiredTheme {
                    MediaMenu(
                        media = media,
                        isOpen = isOpen,
                        onDismiss = { calls += "dismiss" },
                        onSave = { calls += "save" },
                        onShare = { calls += "share" },
                    )
                }
            }
        }
    }

    @Test
    fun `shows the four items while open`() {
        show()
        listOf("save", "share", "copy link", "open in browser").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
    }

    @Test
    fun `shows nothing while closed`() {
        show(isOpen = false)
        compose.onNodeWithText("save").assertDoesNotExist()
    }

    @Test
    fun `save dismisses, then saves`() {
        show()
        compose.onNodeWithText("save").performClick()
        assertEquals(listOf("dismiss", "save"), calls)
    }

    @Test
    fun `share dismisses, then shares`() {
        show()
        compose.onNodeWithText("share").performClick()
        assertEquals(listOf("dismiss", "share"), calls)
    }

    @Test
    fun `copy link puts the full-size address on the clipboard`() {
        show()
        compose.onNodeWithText("copy link").performClick()
        compose.waitForIdle()
        assertEquals(listOf("dismiss"), calls)
        val clip = clipboard?.primaryClip
        assertEquals("https://x.test/full.png", clip?.getItemAt(0)?.text?.toString())
        assertEquals("media link", clip?.description?.label)
    }

    @Test
    fun `open in browser opens the full-size address`() {
        show()
        compose.onNodeWithText("open in browser").performClick()
        assertEquals(listOf("dismiss", "open https://x.test/full.png"), calls)
    }

    @Test
    fun `ignores an address nothing can open`() {
        isOpenable = false
        show()
        compose.onNodeWithText("open in browser").performClick()
        assertEquals(listOf("dismiss"), calls)
    }
}
