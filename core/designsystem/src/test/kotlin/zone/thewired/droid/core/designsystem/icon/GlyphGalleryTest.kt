package zone.thewired.droid.core.designsystem.icon

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.component.EveryTheme
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlyphGalleryTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws every glyph in every theme`() {
        compose.setContent {
            EveryTheme {
                Column(Modifier.padding(8.dp)) {
                    Glyph.entries.chunked(GLYPHS_PER_ROW).forEach { row ->
                        Row {
                            row.forEach { glyph ->
                                Icon(
                                    painter = painterResource(glyph.drawable),
                                    contentDescription = glyph.name,
                                    modifier = Modifier.padding(4.dp).size(24.dp),
                                    tint = WiredTheme.colors.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.onAllNodesWithContentDescription(Glyph.Reply.name).assertCountEquals(ThemeName.entries.size)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `every glyph has a drawable of its own`() {
        assertEquals(
            Glyph.entries.size,
            Glyph.entries
                .map { it.drawable }
                .toSet()
                .size,
        )
    }

    private companion object {
        const val GLYPHS_PER_ROW = 9
    }
}
