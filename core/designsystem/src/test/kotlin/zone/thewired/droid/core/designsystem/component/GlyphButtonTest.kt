package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class GlyphButtonTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `announces the label, and the label with a count above zero`() {
        compose.setContent {
            WiredTheme {
                Row {
                    GlyphButton(glyph = Glyph.Reply, label = "reply", onClick = {}, count = 3)
                    GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = {}, count = 0)
                    GlyphButton(glyph = Glyph.Quote, label = "quote", onClick = {})
                }
            }
        }
        compose.onNodeWithContentDescription("reply 3").assertHasClickAction()
        compose.onNodeWithContentDescription("boost").assertHasClickAction()
        compose.onNodeWithContentDescription("quote").assertHasClickAction()
    }

    @Test
    fun `selected follows isActive`() {
        compose.setContent {
            WiredTheme {
                Row {
                    GlyphButton(glyph = Glyph.Favourite, label = "on", onClick = {}, isActive = true)
                    GlyphButton(glyph = Glyph.Favourite, label = "off", onClick = {})
                }
            }
        }
        compose.onNodeWithContentDescription("on").assertIsSelected()
        compose.onNodeWithContentDescription("off").assertIsNotSelected()
    }

    @Test
    fun `calls onClick when clicked`() {
        var clicks = 0
        compose.setContent {
            WiredTheme { GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = { clicks++ }) }
        }
        compose.onNodeWithContentDescription("boost").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `does not call onClick when disabled`() {
        var clicks = 0
        compose.setContent {
            WiredTheme {
                GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = { clicks++ }, enabled = false)
            }
        }
        compose.onNodeWithContentDescription("boost").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun `keeps a touch target of at least 48dp`() {
        compose.setContent {
            WiredTheme { GlyphButton(glyph = Glyph.More, label = "more", onClick = {}) }
        }
        compose.onNodeWithContentDescription("more").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }
}
