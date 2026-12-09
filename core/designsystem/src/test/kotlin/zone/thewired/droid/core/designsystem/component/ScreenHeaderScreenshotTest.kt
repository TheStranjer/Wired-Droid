package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenHeaderScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws every variant in every theme`() {
        compose.setContent {
            EveryTheme {
                Column {
                    ScreenHeader(title = "timeline")
                    ScreenHeader(title = "thread", onBack = {})
                    ScreenHeader(title = "thread", onBack = {}, account = "@lain@wired.example")
                    ScreenHeader(
                        title = "everyone who boosted or favourited this very long post",
                        onBack = {},
                        account = "@iwakura_lain_of_layer_07@wired.example",
                    )
                    ScreenHeader(title = "media", onBack = {}, account = "@lain@wired.example") {
                        GlyphButton(glyph = Glyph.Download, label = "save", onClick = {})
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows the title as a heading`() {
        compose.setContent { WiredTheme { ScreenHeader(title = "thread") } }
        compose
            .onNodeWithText("> thread")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun `offers back by name and calls onBack`() {
        var backs = 0
        compose.setContent { WiredTheme { ScreenHeader(title = "thread", onBack = { backs++ }) } }
        compose
            .onNodeWithContentDescription("back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `has no back button without onBack`() {
        compose.setContent { WiredTheme { ScreenHeader(title = "timeline") } }
        compose.onNodeWithContentDescription("back").assertDoesNotExist()
    }

    @Test
    fun `shows an action that can be clicked`() {
        var saves = 0
        compose.setContent {
            WiredTheme {
                ScreenHeader(title = "media") {
                    GlyphButton(glyph = Glyph.Download, label = "save", onClick = { saves++ })
                }
            }
        }
        compose.onNodeWithContentDescription("save").assertIsDisplayed().performClick()
        assertEquals(1, saves)
    }

    @Test
    fun `shows the account at the end only when given`() {
        var account by mutableStateOf<String?>("@lain@wired.example")
        compose.setContent { WiredTheme { ScreenHeader(title = "thread", account = account) } }
        compose.onNodeWithText("@lain@wired.example").assertIsDisplayed()
        account = null
        compose.onNodeWithText("@", substring = true).assertDoesNotExist()
    }
}
