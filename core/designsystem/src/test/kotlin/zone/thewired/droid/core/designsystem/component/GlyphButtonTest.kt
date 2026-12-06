package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
    fun `a long press calls onLongClick only, and a tap calls onClick only`() {
        var clicks = 0
        var longClicks = 0
        compose.setContent {
            WiredTheme {
                GlyphButton(
                    glyph = Glyph.Boost,
                    label = "boost",
                    onClick = { clicks++ },
                    onLongClick = { longClicks++ },
                )
            }
        }
        compose.onNodeWithContentDescription("boost").performTouchInput { longClick() }
        assertEquals(1, longClicks)
        assertEquals(0, clicks)
        compose.onNodeWithContentDescription("boost").performClick()
        assertEquals(1, clicks)
        assertEquals(1, longClicks)
    }

    @Test
    fun `offers the long press to screen readers under longClickLabel`() {
        compose.setContent {
            WiredTheme {
                GlyphButton(
                    glyph = Glyph.Boost,
                    label = "boost",
                    onClick = {},
                    onLongClick = {},
                    longClickLabel = "who boosted",
                )
            }
        }
        compose.onNodeWithContentDescription("boost").assert(
            SemanticsMatcher("long click is labelled 'who boosted'") {
                it.config.getOrNull(SemanticsActions.OnLongClick)?.label == "who boosted"
            },
        )
    }

    @Test
    fun `has no long click action without onLongClick`() {
        compose.setContent {
            WiredTheme { GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = {}) }
        }
        compose
            .onNodeWithContentDescription("boost")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnLongClick))
    }

    @Test
    fun `ignores a long press when disabled`() {
        var clicks = 0
        var longClicks = 0
        compose.setContent {
            WiredTheme {
                GlyphButton(
                    glyph = Glyph.Boost,
                    label = "boost",
                    onClick = { clicks++ },
                    enabled = false,
                    onLongClick = { longClicks++ },
                )
            }
        }
        compose.onNodeWithContentDescription("boost").performTouchInput { longClick() }
        assertEquals(0, longClicks)
        assertEquals(0, clicks)
    }

    @Test
    fun `keeps a touch target of at least 48dp`() {
        compose.setContent {
            WiredTheme { GlyphButton(glyph = Glyph.More, label = "more", onClick = {}) }
        }
        compose.onNodeWithContentDescription("more").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `a badged count is not appended to the spoken label`() {
        compose.setContent {
            WiredTheme {
                Row {
                    GlyphButton(
                        glyph = Glyph.Favourite,
                        label = "3 favourites",
                        onClick = {},
                        count = 3,
                        isCountBadged = true,
                    )
                    GlyphButton(glyph = Glyph.Reply, label = "reply", onClick = {}, count = 3)
                    GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = {}, count = 0, isCountBadged = true)
                }
            }
        }
        compose.onNodeWithContentDescription("3 favourites", substring = false).assertHasClickAction()
        compose.onNodeWithContentDescription("reply 3").assertHasClickAction()
        compose.onNodeWithContentDescription("boost").assertHasClickAction()
    }

    @Test
    fun `shows the text while the description stays the label`() {
        compose.setContent {
            WiredTheme { GlyphButton(glyph = Glyph.Favourite, label = "timeline", onClick = {}, text = "news") }
        }
        compose.onNodeWithText("news", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("timeline").assertHasClickAction()
    }

    @Test
    fun `a tinted button still clicks`() {
        var clicks = 0
        compose.setContent {
            WiredTheme {
                GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = { clicks++ }, tint = Color.Red)
            }
        }
        compose.onNodeWithContentDescription("boost").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a lit button is not selected, an active one is`() {
        compose.setContent {
            WiredTheme {
                Row {
                    GlyphButton(glyph = Glyph.Favourite, label = "lit", onClick = {}, isLit = true)
                    GlyphButton(glyph = Glyph.Favourite, label = "active", onClick = {}, isActive = true)
                    GlyphButton(glyph = Glyph.Favourite, label = "off", onClick = {}, isLit = true, enabled = false)
                }
            }
        }
        compose.onNodeWithContentDescription("lit").assertIsNotSelected()
        compose.onNodeWithContentDescription("active").assertIsSelected()
        compose.onNodeWithContentDescription("off").assertIsNotEnabled()
    }

    @Test
    fun `a marked button keeps its click action and label`() {
        var clicks = 0
        compose.setContent {
            WiredTheme {
                GlyphButton(
                    glyph = Glyph.Reply,
                    label = "reply",
                    onClick = { clicks++ },
                    count = 3,
                    text = "reply",
                    isMarked = true,
                )
            }
        }
        compose
            .onNodeWithContentDescription("reply 3")
            .assertHasClickAction()
            .assertIsNotSelected()
            .performClick()
        assertEquals(1, clicks)
    }
}
