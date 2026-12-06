package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlyphDividerScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws between two buttons in every theme`() {
        compose.setContent {
            EveryTheme {
                Row {
                    GlyphButton(glyph = Glyph.Reply, label = "reply", onClick = {})
                    GlyphDivider()
                    GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = {})
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
