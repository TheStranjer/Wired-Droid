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
import zone.thewired.droid.core.protocol.admin.AdminEmojiPackMetadata
import zone.thewired.droid.core.testing.AdminSamples
import kotlin.test.Test

/** Draws the get-packs screen and its download question. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class EmojiRemoteScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions =
        EmojiRemoteActions(
            onBack = {},
            onBrowse = {},
            onDownload = { _, _ -> },
            onImport = {},
            onUploadArchive = {},
            onDismiss = {},
        )

    /** Shows the screen as [state] holds it, over one pack to download and one not, in the current theme. */
    private fun show(state: EmojiRemoteUiState) {
        val data =
            EmojiPacksFixtures.loaded(
                listOf(
                    AdminSamples.emojiPack("blobs"),
                    AdminSamples.emojiPack("cats", 1).copy(metadata = AdminEmojiPackMetadata()),
                ),
            )
        val serverField = TextFieldState()
        val archiveName = TextFieldState()
        compose.setContent {
            val packs = data.collectAsLazyPagingItems()
            WiredTheme(theme) {
                EmojiRemoteScreen(
                    state = state,
                    serverField = serverField,
                    archiveName = archiveName,
                    packs = packs,
                    actions = actions,
                    account = "@lain@wired.example",
                )
            }
        }
    }

    @Test
    fun `draws the browsed packs in every theme`() {
        show(EmojiRemoteUiState(server = "other.example", added = "blobs"))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/EmojiRemote_${next.name}.png")
        }
    }

    @Test
    fun `draws the screen before a browse`() {
        show(EmojiRemoteUiState())
        compose.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the download question`() {
        show(EmojiRemoteUiState(server = "other.example"))
        compose.onNodeWithText("[download]").performClick()
        compose.onNodeWithText("> download blobs").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/EmojiRemote_DownloadDialog.png")
    }
}
