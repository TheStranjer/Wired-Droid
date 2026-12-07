package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TOOLS = 7

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w480dp-h900dp")
class GlyphFitRowTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun showRow(
        width: Dp,
        count: Int? = null,
        tools: Int = TOOLS,
    ) {
        compose.setContent {
            WiredTheme {
                Box(Modifier.width(width)) {
                    GlyphFitRow { areCountsBadged ->
                        repeat(tools) { index ->
                            GlyphButton(
                                glyph = Glyph.More,
                                label = "tool $index",
                                onClick = {},
                                count = count,
                                isCountBadged = areCountsBadged,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun tops(description: (Int) -> String = { "tool $it" }): List<Dp> =
        (0 until TOOLS).map { compose.onNodeWithContentDescription(description(it)).getUnclippedBoundsInRoot().top }

    private fun assertOneRowOfWidth(
        expected: Float,
        description: (Int) -> String = { "tool $it" },
    ) {
        assertEquals(1, tops(description).distinct().size)
        repeat(TOOLS) { index ->
            val bounds = compose.onNodeWithContentDescription(description(index)).getUnclippedBoundsInRoot()
            assertEquals(expected, (bounds.right - bounds.left).value, 1f)
        }
    }

    @Test
    fun `at 412dp it is one row of 48dp buttons`() {
        showRow(width = 412.dp)
        assertOneRowOfWidth(48f)
    }

    @Test
    fun `at 480dp with counts of 10 the counts stay beside the glyphs`() {
        showRow(width = 480.dp, count = 10)
        compose.onNodeWithContentDescription("tool 0 10").assertExists()
        assertEquals(1, tops { "tool $it 10" }.distinct().size)
    }

    @Test
    fun `at 300dp it is one row of 40dp buttons`() {
        showRow(width = 300.dp)
        assertOneRowOfWidth(40f)
    }

    @Test
    fun `at 360dp with counts of 1000 the counts are badged on 40dp buttons`() {
        showRow(width = 360.dp, count = 1000)
        compose.onNodeWithContentDescription("tool 0").assertExists()
        assertOneRowOfWidth(40f)
    }

    @Test
    fun `at 250dp it is one row of 32dp buttons`() {
        showRow(width = 250.dp)
        assertOneRowOfWidth(32f)
    }

    @Test
    fun `at 150dp it still is one row of 32dp buttons`() {
        showRow(width = 150.dp)
        assertOneRowOfWidth(32f)
    }

    @Test
    fun `one child does not crash`() {
        showRow(width = 250.dp, tools = 1)
        compose.onNodeWithContentDescription("tool 0").assertExists()
    }

    @Test
    fun `no children do not crash`() {
        showRow(width = 250.dp, tools = 0)
        compose.onNodeWithContentDescription("tool 0").assertDoesNotExist()
    }

    @Test
    fun `growing the width puts the row back to 48dp buttons`() {
        var width by mutableStateOf(250.dp)
        compose.setContent {
            WiredTheme {
                Box(Modifier.width(width)) {
                    GlyphFitRow { areCountsBadged ->
                        repeat(TOOLS) { index ->
                            GlyphButton(
                                glyph = Glyph.More,
                                label = "tool $index",
                                onClick = {},
                                isCountBadged = areCountsBadged,
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("tool 0").assertWidthIsEqualTo(32.dp)
        width = 412.dp
        compose.waitForIdle()
        repeat(TOOLS) { compose.onNodeWithContentDescription("tool $it").assertWidthIsEqualTo(48.dp) }
    }
}
