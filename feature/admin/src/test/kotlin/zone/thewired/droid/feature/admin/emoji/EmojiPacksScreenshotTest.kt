package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState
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
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import kotlin.test.Test

/** Draws the emoji packs list and its new pack dialog. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class EmojiPacksScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions =
        EmojiPacksActions(
            onBack = {},
            onOpenPack = {},
            onCreatePack = {},
            onReload = {},
            onDismissNotice = {},
            onDismissError = {},
            onOpenRemote = {},
        )

    /** Shows the list of [shown] as [state] holds it, in the current theme. */
    private fun show(
        shown: List<AdminEmojiPack>,
        state: EmojiPacksUiState = EmojiPacksUiState(),
    ) {
        val data = EmojiPacksFixtures.loaded(shown)
        val newPackName = TextFieldState()
        compose.setContent {
            val packs = data.collectAsLazyPagingItems()
            WiredTheme(theme) {
                EmojiPacksScreen(
                    account = "@lain@wired.example",
                    state = state,
                    newPackName = newPackName,
                    packs = packs,
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `draws the packs in every theme`() {
        show(EmojiPacksFixtures.packs, state = EmojiPacksUiState(isReloaded = true))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiPacks_${next.name}.png")
        }
    }

    @Test
    fun `draws the empty packs list`() {
        show(emptyList())
        compose.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the new pack dialog`() {
        show(EmojiPacksFixtures.packs)
        compose.onNodeWithText("[new pack]").performClick()
        compose.onNodeWithText("> new emoji pack").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/EmojiPacks_NewPackDialog.png")
    }
}
