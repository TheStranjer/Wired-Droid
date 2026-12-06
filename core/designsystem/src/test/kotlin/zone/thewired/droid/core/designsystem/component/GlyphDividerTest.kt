package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
class GlyphDividerTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `adds nothing to the semantics tree`() {
        compose.setContent {
            WiredTheme {
                Row {
                    GlyphButton(glyph = Glyph.Reply, label = "reply", onClick = {})
                    GlyphDivider()
                    GlyphButton(glyph = Glyph.Boost, label = "boost", onClick = {})
                }
            }
        }
        compose.onNodeWithContentDescription("reply").assertHasClickAction()
        compose.onNodeWithContentDescription("boost").assertHasClickAction()
        compose.onAllNodes(hasClickAction()).assertCountEquals(2)
    }
}
