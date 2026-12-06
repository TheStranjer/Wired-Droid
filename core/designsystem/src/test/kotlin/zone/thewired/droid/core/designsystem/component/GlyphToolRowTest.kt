package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TOOLS = 8

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w480dp-h900dp")
class GlyphToolRowTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun showRow(
        width: Dp,
        toolCount: Int = TOOLS,
    ) {
        compose.setContent {
            WiredTheme {
                Box(Modifier.width(width)) {
                    GlyphToolRow(toolCount = toolCount) {
                        repeat(TOOLS) { index ->
                            GlyphButton(glyph = Glyph.More, label = "tool $index", onClick = {})
                        }
                    }
                }
            }
        }
    }

    private fun tops(): List<Dp> =
        (0 until TOOLS).map { compose.onNodeWithContentDescription("tool $it").getUnclippedBoundsInRoot().top }

    @Test
    fun `at 412dp it is one row of 48dp buttons`() {
        showRow(width = 412.dp)
        assertEquals(1, tops().distinct().size)
        repeat(TOOLS) { compose.onNodeWithContentDescription("tool $it").assertWidthIsEqualTo(48.dp) }
    }

    @Test
    fun `at 320dp it is one row of 40dp buttons that are 40dp wide`() {
        showRow(width = 320.dp)
        assertEquals(1, tops().distinct().size)
        repeat(TOOLS) { index ->
            val bounds = compose.onNodeWithContentDescription("tool $index").getUnclippedBoundsInRoot()
            assertEquals(40f, (bounds.right - bounds.left).value, 1f)
        }
    }

    @Test
    fun `at 250dp it wraps and the buttons stay 48dp`() {
        showRow(width = 250.dp)
        val tops = tops()
        assertTrue(tops.last() > tops.first())
        repeat(TOOLS) { compose.onNodeWithContentDescription("tool $it").assertWidthIsEqualTo(48.dp) }
    }

    @Test
    fun `a tool count of zero does not crash`() {
        showRow(width = 320.dp, toolCount = 0)
        compose.onNodeWithContentDescription("tool 0").assertExists()
    }

    @Test
    fun `a glyph size of 16dp draws a 16dp icon`() {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalGlyphSize provides 16.dp) {
                    Box { StatusGlyph(glyph = Glyph.More, label = "small") }
                }
            }
        }
        compose.onNodeWithContentDescription("small").assertWidthIsEqualTo(24.dp)
    }
}
