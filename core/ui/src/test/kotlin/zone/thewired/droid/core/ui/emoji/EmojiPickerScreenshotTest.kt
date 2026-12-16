package zone.thewired.droid.core.ui.emoji

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.ui.account.EmojiShelf
import zone.thewired.droid.core.ui.account.LocalCustomEmojis
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmojiPickerScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val loadDispatcher = UnconfinedTestDispatcher()

    private val emojis =
        listOf(
            CustomEmoji(shortcode = "wiredcat", url = "https://x.test/wiredcat.png", category = "cats"),
            CustomEmoji(shortcode = "tabby", url = "https://x.test/tabby.png", category = "cats"),
            CustomEmoji(shortcode = "plain", url = "https://x.test/plain.png"),
        )

    // The picker with the phone's own glyph check, on the bar colour the sheet has.
    @Composable
    private fun Picker(remote: CustomEmoji? = null) {
        val shelf = EmojiShelf(custom = emojis, remote = listOfNotNull(remote))
        Box(Modifier.background(WiredTheme.colors.barBackground).height(480.dp)) {
            CompositionLocalProvider(LocalCustomEmojis provides shelf) {
                EmojiPickerContent(
                    isCustomAllowed = true,
                    onPick = {},
                    canDraw = ::hasGlyph,
                    loadDispatcher = loadDispatcher,
                    isRemoteAllowed = true,
                )
            }
        }
    }

    // The emoji images do not load under Robolectric; the pictures show the space reserved for them.
    @Test
    fun `draws the picker content in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent {
            WiredTheme(theme) { Picker() }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPicker_${next.name}.png")
        }
    }

    @Test
    fun `draws the picker at double font size`() {
        compose.setContent {
            val density = Density(density = LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides density) {
                WiredTheme(ThemeName.Wired) { Picker() }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPicker_large_font.png")
    }

    @Test
    fun `draws the skin tones of a long-pressed emoji`() {
        compose.setContent {
            WiredTheme(ThemeName.Wired) { Picker() }
        }
        compose.onNodeWithContentDescription("people & body").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("waving hand").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPicker_skin_tones.png")
    }

    @Test
    fun `draws what a search finds`() {
        compose.setContent {
            WiredTheme(ThemeName.Wired) { Picker() }
        }
        compose.onNode(hasSetTextAction()).performTextInput("wheel")
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPicker_search.png")
    }

    @Test
    fun `draws another instance's emoji under its domain`() {
        val remote =
            CustomEmoji(shortcode = "blobcat", url = "https://misskey.test/blobcat.png", domain = "misskey.test")
        compose.setContent {
            WiredTheme(ThemeName.Wired) { Picker(remote = remote) }
        }
        compose.onNode(hasSetTextAction()).performTextInput("blob")
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPicker_remote.png")
    }
}
