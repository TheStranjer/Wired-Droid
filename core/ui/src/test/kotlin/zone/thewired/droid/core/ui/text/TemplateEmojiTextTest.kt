package zone.thewired.droid.core.ui.text

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TemplateEmojiTextTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val placeholder = """%1${'$'}s"""

    @Test
    fun `splits a template that starts with the placeholder`() {
        assertEquals("" to " boosted", splitTemplate("$placeholder boosted"))
    }

    @Test
    fun `splits a template that ends with the placeholder`() {
        assertEquals("replying to " to "", splitTemplate("replying to $placeholder"))
    }

    @Test
    fun `splits a template with the placeholder in the middle`() {
        assertEquals("a " to " b", splitTemplate("a $placeholder b"))
    }

    @Test
    fun `keeps a template without a placeholder whole before it`() {
        assertEquals("replying to a post" to "", splitTemplate("replying to a post"))
    }

    @Test
    fun `shows the argument in its colour and the rest in the text colour`() {
        val argumentColor = Color.Red
        compose.setContent {
            WiredTheme {
                TemplateEmojiText(
                    template = "$placeholder boosted",
                    argument = "Kerosene",
                    emojis = EmojiSet(emptyList()),
                    argumentColor = argumentColor,
                )
            }
        }

        val shown = shownText("Kerosene boosted")
        assertEquals("Kerosene boosted", shown.text)
        val span = shown.spanStyles.single()
        assertEquals("Kerosene", shown.text.substring(span.start, span.end))
        assertEquals(argumentColor, span.item.color)
    }

    @Test
    fun `draws an emoji of the argument inside its coloured span`() {
        val blobCat = CustomEmoji(shortcode = "blob-cat", url = "https://x.example/blob-cat.png")
        compose.setContent {
            WiredTheme {
                TemplateEmojiText(
                    template = "↻ $placeholder boosted",
                    argument = "Erin :blob-cat:",
                    emojis = EmojiSet(listOf(blobCat)),
                    argumentColor = Color.Red,
                )
            }
        }

        val shown = shownText("↻ Erin :blob-cat: boosted")
        val span = shown.spanStyles.single()
        assertEquals("Erin :blob-cat:", shown.text.substring(span.start, span.end))
    }

    @Test
    fun `is skipped when its parent redraws with the same arguments`() {
        var tick by mutableIntStateOf(0)
        val emojis = EmojiSet(emptyList())
        compose.setContent {
            WiredTheme {
                Column {
                    Text(text = "tick $tick")
                    TemplateEmojiText(
                        template = "$placeholder boosted",
                        argument = "Kerosene",
                        emojis = emojis,
                        argumentColor = Color.Red,
                    )
                }
            }
        }

        tick = 1
        compose.waitForIdle()

        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithText("Kerosene boosted").assertIsDisplayed()
    }

    @Test
    fun `draws annotated text with the default look and is skipped on the same arguments`() {
        var tick by mutableIntStateOf(0)
        val annotated = AnnotatedString("plain words")
        val slots = EmojiSlots(emptyMap())
        compose.setContent {
            WiredTheme {
                Column {
                    Text(text = "tick $tick")
                    AnnotatedEmojiText(annotated = annotated, slots = slots)
                }
            }
        }

        tick = 1
        compose.waitForIdle()

        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithText("plain words").assertIsDisplayed()
    }

    private fun shownText(text: String) =
        checkNotNull(
            compose
                .onNodeWithText(text, useUnmergedTree = true)
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsProperties.Text)
                ?.single(),
        )
}
