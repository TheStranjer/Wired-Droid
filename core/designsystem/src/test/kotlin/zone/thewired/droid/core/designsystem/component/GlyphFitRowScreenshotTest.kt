package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import kotlin.test.Test

private val COUNTS = listOf(null, 12, 1000, null, 7, null, 250)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w480dp-h900dp")
class GlyphFitRowScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws the row at 412, 300 and 250dp in every theme`() {
        compose.setContent {
            EveryTheme {
                Column {
                    listOf(412, 300, 250).forEach { width ->
                        Box(Modifier.width(width.dp)) {
                            GlyphFitRow { areCountsBadged ->
                                COUNTS.forEachIndexed { index, count ->
                                    GlyphButton(
                                        glyph = Glyph.More,
                                        label = "tool $index",
                                        onClick = {},
                                        count = count,
                                        isActive = index == 0,
                                        isCountBadged = areCountsBadged,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
