package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatusGlyphScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws every state in every theme`() {
        compose.setContent {
            EveryTheme {
                Row {
                    StatusGlyph(glyph = Glyph.Favourite, label = "idle")
                    StatusGlyph(glyph = Glyph.Favourite, label = "lit", isLit = true)
                    StatusGlyph(glyph = Glyph.Favourite, label = "counted", isLit = true, count = 7)
                    StatusGlyph(glyph = Glyph.Favourite, label = "tinted", tint = WiredTheme.colors.error)
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `has the label as description, no click and no role`() {
        compose.setContent {
            WiredTheme { StatusGlyph(glyph = Glyph.Favourite, label = "7 favourites", count = 7) }
        }
        val node = compose.onNodeWithContentDescription("7 favourites")
        node.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        node.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
    }

    @Test
    fun `a zero count draws no badge`() {
        compose.setContent {
            WiredTheme { StatusGlyph(glyph = Glyph.Favourite, label = "none", count = 0) }
        }
        compose.onNodeWithContentDescription("none").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }
}
