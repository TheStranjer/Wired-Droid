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
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlyphButtonScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws every state in every theme`() {
        compose.setContent {
            EveryTheme {
                Row {
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {})
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, count = 3)
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, isActive = true)
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, count = 3, isActive = true)
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, enabled = false)
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, count = 3, enabled = false)
                }
                Row {
                    GlyphButton(glyph = Glyph.Favourite, label = "news", onClick = {}, text = "news")
                    GlyphButton(glyph = Glyph.Favourite, label = "news", onClick = {}, text = "news", isActive = true)
                    GlyphButton(
                        glyph = Glyph.Favourite,
                        label = "3 likes",
                        onClick = {},
                        count = 3,
                        isCountBadged = true,
                    )
                    GlyphButton(
                        glyph = Glyph.Favourite,
                        label = "1000 likes",
                        onClick = {},
                        count = 1000,
                        isCountBadged = true,
                    )
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, tint = WiredTheme.colors.error)
                }
                Row {
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, isLit = true)
                    GlyphButton(glyph = Glyph.Favourite, label = "like", onClick = {}, isMarked = true)
                    GlyphButton(
                        glyph = Glyph.Favourite,
                        label = "like",
                        onClick = {},
                        count = 3,
                        isLit = true,
                        isMarked = true,
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
