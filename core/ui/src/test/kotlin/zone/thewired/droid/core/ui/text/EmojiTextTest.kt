package zone.thewired.droid.core.ui.text

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmojiTextTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val blobCat = CustomEmoji(shortcode = "blob-cat", url = "https://x.example/blob-cat.png")
    private val fox = CustomEmoji(shortcode = "mastofox", url = "https://x.example/fox.png")
    private val remoteFox = CustomEmoji(shortcode = "foxtan@poster.place", url = "https://p/f.png")

    @Test
    fun `a known shortcode becomes an inline slot with its image`() {
        val (text, urls) = buildEmojiText("Erin :blob-cat:", listOf(blobCat))

        assertEquals("Erin :blob-cat:", text.text)
        assertEquals(mapOf("emoji:blob-cat" to "https://x.example/blob-cat.png"), urls)
    }

    @Test
    fun `an unknown shortcode stays text`() {
        val (text, urls) = buildEmojiText("Erin :nope:", listOf(blobCat))

        assertEquals("Erin :nope:", text.text)
        assertTrue(urls.isEmpty())
    }

    @Test
    fun `a remote shortcode becomes an inline slot with its image`() {
        val (text, urls) = buildEmojiText("liked :foxtan@poster.place:", listOf(remoteFox))

        assertEquals("liked :foxtan@poster.place:", text.text)
        assertEquals(mapOf("emoji:foxtan@poster.place" to "https://p/f.png"), urls)
    }

    @Test
    fun `an at sign without a host part stays text`() {
        val (text, urls) = buildEmojiText(":foxtan@:", listOf(remoteFox))

        assertEquals(":foxtan@:", text.text)
        assertTrue(urls.isEmpty())
    }

    @Test
    fun `two emoji keep their order around the text between them`() {
        val (text, urls) = buildEmojiText(":mastofox: and :blob-cat: end", listOf(blobCat, fox))

        assertEquals(":mastofox: and :blob-cat: end", text.text)
        assertEquals(listOf("emoji:mastofox", "emoji:blob-cat"), urls.keys.toList())
    }

    @Test
    fun `a lone colon and an empty pair stay text`() {
        val (text, urls) = buildEmojiText("a : b :: c", listOf(blobCat))

        assertEquals("a : b :: c", text.text)
        assertTrue(urls.isEmpty())
    }

    @Test
    fun `an empty emoji list returns the text unchanged`() {
        val (text, urls) = buildEmojiText("Erin :blob-cat:", emptyList())

        assertEquals("Erin :blob-cat:", text.text)
        assertTrue(urls.isEmpty())
    }

    @Test
    fun `draws a known emoji as an image`() {
        compose.setContent { WiredTheme { EmojiText(text = "Erin :blob-cat:", emojis = EmojiSet(listOf(blobCat))) } }

        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `draws text without emoji as plain text`() {
        compose.setContent { WiredTheme { EmojiText(text = "Erin :nope:", emojis = EmojiSet(listOf(blobCat))) } }

        compose.onNodeWithText("Erin :nope:").assertIsDisplayed()
        compose.onNodeWithContentDescription(":nope:").assertDoesNotExist()
    }

    @Test
    fun `redraws itself when the text style it inherits changes`() {
        var inherited by mutableStateOf(TextStyle(fontSize = 12.sp))
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalTextStyle provides inherited) {
                    EmojiText(text = "Erin :blob-cat:", emojis = EmojiSet(listOf(blobCat)))
                }
            }
        }

        inherited = TextStyle(fontSize = 20.sp)
        compose.waitForIdle()

        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `is skipped when its parent redraws with the same arguments`() {
        var tick by mutableIntStateOf(0)
        val emojis = EmojiSet(listOf(blobCat))
        compose.setContent {
            WiredTheme {
                Column {
                    Text(text = "tick $tick")
                    EmojiText(text = "Erin :blob-cat:", emojis = emojis)
                }
            }
        }

        tick = 1
        compose.waitForIdle()

        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
    }
}
