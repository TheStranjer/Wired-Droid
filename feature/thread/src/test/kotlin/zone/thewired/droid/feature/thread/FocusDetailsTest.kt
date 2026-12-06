package zone.thewired.droid.feature.thread

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import kotlin.test.Test
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FocusDetailsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun show(post: Post) {
        compose.setContent { WiredTheme { FocusDetails(post = post) } }
    }

    private fun unedited(): Post = ThreadFixtures.post("3").copy(editedAt = null, boostsCount = 2)

    @Test
    fun `shows when a post was written and not when it was edited if it was not`() {
        show(unedited())
        compose.onNodeWithTag(DATE_TAG).assertIsDisplayed()
        compose.onNodeWithTag(EDITED_TAG).assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says when an edited post was edited`() {
        show(unedited().copy(editedAt = Instant.fromEpochSeconds(1_700_003_600L)))
        compose.onNodeWithTag(DATE_TAG).assertIsDisplayed()
        compose.onNodeWithTag(EDITED_TAG).assertIsDisplayed()
        compose.onNodeWithText("edited", substring = true).assertIsDisplayed()
    }

    @Test
    fun `has no engagement button left`() {
        show(unedited())
        compose.onNodeWithContentDescription("2 boosts").assertDoesNotExist()
    }
}
