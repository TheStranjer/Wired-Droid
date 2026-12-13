package zone.thewired.droid.feature.admin.emoji

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

/** Draws the emoji pack screen and its delete question. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp")
class EmojiPackScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions =
        EmojiPackActions(
            onBack = {},
            onRetry = {},
            onSetShared = {},
            onSave = {},
            onAddEmoji = {},
            onRename = { _, _ -> },
            onDeleteEmoji = {},
            onDeletePack = {},
            onDismissError = {},
        )

    /** Shows the screen as [state] holds it, with two emoji, in the current theme. */
    private fun show(state: EmojiPackUiState = EmojiPackFixtures.state) {
        val data = EmojiPackFixtures.loaded(EmojiPackFixtures.emoji)
        val fields = EmojiPackFixtures.fields()
        compose.setContent {
            val emoji = data.collectAsLazyPagingItems()
            WiredTheme(theme) {
                EmojiPackScreen(
                    packName = "blobs",
                    state = state,
                    fields = fields,
                    emoji = emoji,
                    actions = actions,
                    account = "@lain@wired.example",
                )
            }
        }
    }

    @Test
    fun `draws the pack in every theme`() {
        show()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPack_${next.name}.png")
        }
    }

    @Test
    fun `draws a refused shortcode`() {
        show(EmojiPackFixtures.state.copy(problem = EmojiPackProblem.BadShortcode))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPack_BadShortcode.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the question before the pack is deleted`() {
        show()
        compose.onNodeWithText("[delete pack]").performClick()
        compose.onNodeWithText("> delete the pack blobs?").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/EmojiPack_DeleteDialog.png")
    }
}
