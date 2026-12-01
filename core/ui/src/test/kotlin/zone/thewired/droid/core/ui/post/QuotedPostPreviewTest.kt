package zone.thewired.droid.core.ui.post

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuotedPostPreviewTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `shows the post's author and text`() {
        compose.setContent {
            WiredTheme {
                QuotedPostPreview(post = PostFixtures.quoted(), now = PostFixtures.now)
            }
        }

        compose.onNodeWithText("@erin@wired.test", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Quoted body", useUnmergedTree = true).assertIsDisplayed()
    }
}
