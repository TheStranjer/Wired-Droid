package zone.thewired.droid.core.ui.emoji

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.ui.account.LocalCustomEmojis
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp")
class EmojiPickerSheetTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<EmojiChoice>()

    private val emojis =
        listOf(
            CustomEmoji(shortcode = "wiredcat", url = "https://x.test/wiredcat.png", category = "cats"),
            CustomEmoji(shortcode = "blobfox", url = "https://x.test/blobfox.png", category = "foxes"),
        )

    private fun show(isCustomAllowed: Boolean = true) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalCustomEmojis provides emojis) {
                    EmojiPickerSheet(onPick = { picked += it }, onDismiss = {}, isCustomAllowed = isCustomAllowed)
                }
            }
        }
    }

    @Test
    fun `shows the title, the search field and a header for each category`() {
        show()

        compose.onNodeWithText("> pick an emoji").assertIsDisplayed()
        compose.onNodeWithText("search emoji").assertIsDisplayed()
        compose.onNodeWithText("cats").assertIsDisplayed()
        compose.onNodeWithText("foxes").assertIsDisplayed()
    }

    @Test
    fun `tapping a custom emoji picks it with its image`() {
        show()

        compose.onNodeWithContentDescription(":wiredcat:").performClick()

        assertEquals(listOf(EmojiChoice("wiredcat", "https://x.test/wiredcat.png")), picked)
    }

    @Test
    fun `tapping a Unicode emoji picks it without an image`() {
        show()

        compose.onNodeWithText("standard").assertExists()
        compose.onNodeWithText("👍").performClick()

        assertEquals(listOf(EmojiChoice("👍", null)), picked)
    }

    @Test
    fun `typing narrows the custom emoji and hides the standard ones`() {
        show()

        compose.onNode(hasSetTextAction()).performTextInput("wired")

        compose.onNodeWithContentDescription(":wiredcat:").assertExists()
        compose.onNodeWithContentDescription(":blobfox:").assertDoesNotExist()
        compose.onNodeWithText("standard").assertDoesNotExist()
        compose.onNodeWithText("👍").assertDoesNotExist()
    }

    @Test
    fun `says so when nothing matches`() {
        show()

        compose.onNode(hasSetTextAction()).performTextInput("zzz")

        compose.onNodeWithText("no emoji match").assertIsDisplayed()
    }

    @Test
    fun `hides custom emoji when the server only takes Unicode`() {
        show(isCustomAllowed = false)

        compose.onNodeWithContentDescription(":wiredcat:").assertDoesNotExist()
        compose.onNodeWithText("cats").assertDoesNotExist()
        compose.onNodeWithText("👍").assertExists()
    }

    @Test
    fun `files custom emoji without a category under custom`() {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(
                    LocalCustomEmojis provides listOf(CustomEmoji(shortcode = "plain", url = "https://x.test/p.png")),
                ) {
                    EmojiPickerSheet(onPick = {}, onDismiss = {})
                }
            }
        }

        compose.onNodeWithText("custom").assertIsDisplayed()
    }
}
