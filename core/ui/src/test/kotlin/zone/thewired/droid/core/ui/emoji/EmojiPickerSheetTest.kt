package zone.thewired.droid.core.ui.emoji

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp")
class EmojiPickerSheetTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<EmojiChoice>()

    private val loadDispatcher = UnconfinedTestDispatcher()

    private val emojis =
        listOf(
            CustomEmoji(shortcode = "wiredcat", url = "https://x.test/wiredcat.png", category = "cats"),
            CustomEmoji(shortcode = "blobfox", url = "https://x.test/blobfox.png", category = "foxes"),
        )

    private fun show(
        isCustomAllowed: Boolean = true,
        custom: List<CustomEmoji> = emojis,
        canDraw: (String) -> Boolean = { true },
    ) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalCustomEmojis provides custom) {
                    EmojiPickerSheet(
                        onPick = { picked += it },
                        onDismiss = {},
                        isCustomAllowed = isCustomAllowed,
                        canDraw = canDraw,
                        loadDispatcher = loadDispatcher,
                    )
                }
            }
        }
    }

    // The content without the sheet: the sheet's own window would replace the density given here.
    private fun showContentAtFontScale(fontScale: Float) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(
                    LocalCustomEmojis provides emojis,
                    LocalDensity provides Density(density = LocalDensity.current.density, fontScale = fontScale),
                ) {
                    EmojiPickerContent(
                        isCustomAllowed = true,
                        onPick = {},
                        canDraw = { true },
                        loadDispatcher = loadDispatcher,
                    )
                }
            }
        }
    }

    private fun search(query: String) {
        compose.onNode(hasSetTextAction()).performTextInput(query)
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
    fun `the standard groups are headed`() {
        show()

        compose.onNodeWithText("smileys & emotion").assertIsDisplayed()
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

        compose.onNodeWithContentDescription("grinning face").performClick()

        assertEquals(listOf(EmojiChoice(emoji = "😀", url = null, name = "grinning face")), picked)
    }

    @Test
    fun `searching wheel finds the wheel`() {
        show()

        search("wheel")

        compose.onNodeWithText("matches").assertIsDisplayed()
        compose.onNodeWithContentDescription("wheel").assertIsDisplayed().performClick()
        assertEquals(
            listOf(EmojiChoice(emoji = "🛞", url = null, name = "wheel", skinTones = emptyList())),
            picked,
        )
    }

    @Test
    fun `an emoji the phone cannot draw is left out`() {
        show(canDraw = { it != "😀" })

        compose.onNodeWithContentDescription("grinning face").assertDoesNotExist()
        compose.onNodeWithContentDescription("grinning face with big eyes").assertExists()
    }

    @Test
    fun `typing narrows the custom emoji and hides the standard ones`() {
        show()

        search("wired")

        compose.onNodeWithContentDescription(":wiredcat:").assertExists()
        compose.onNodeWithContentDescription(":blobfox:").assertDoesNotExist()
        compose.onNodeWithText("smileys & emotion").assertDoesNotExist()
        compose.onNodeWithContentDescription("grinning face").assertDoesNotExist()
    }

    @Test
    fun `nothing matching says so`() {
        show()

        search("zzzzqqq")

        compose.onNodeWithText("no emoji match").assertIsDisplayed()
    }

    @Test
    fun `hides custom emoji when the server only takes Unicode`() {
        show(isCustomAllowed = false)

        compose.onNodeWithContentDescription(":wiredcat:").assertDoesNotExist()
        compose.onNodeWithText("cats").assertDoesNotExist()
        compose.onNodeWithContentDescription("grinning face").assertExists()
    }

    @Test
    fun `cells keep 48dp at the normal font size`() {
        show()

        compose.onNodeWithContentDescription("grinning face").assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun `cells grow with the font size`() {
        showContentAtFontScale(2f)

        compose
            .onNodeWithContentDescription("grinning face")
            .assertHeightIsAtLeast(96.dp)
            .assertWidthIsAtLeast(96.dp)
    }

    @Test
    fun `cells never shrink below 48dp`() {
        showContentAtFontScale(0.85f)

        compose.onNodeWithContentDescription("grinning face").assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun `custom emoji grow with the font size`() {
        showContentAtFontScale(2f)

        compose
            .onNodeWithContentDescription(":wiredcat:", useUnmergedTree = true)
            .assertHeightIsAtLeast(64.dp)
    }

    @Test
    fun `files custom emoji without a category under custom`() {
        show(custom = listOf(CustomEmoji(shortcode = "plain", url = "https://x.test/p.png")))

        compose.onNodeWithText("custom").assertIsDisplayed()
    }
}
