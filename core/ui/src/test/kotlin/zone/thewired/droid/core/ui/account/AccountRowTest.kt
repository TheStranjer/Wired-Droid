package zone.thewired.droid.core.ui.account

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.ui.post.PostFixtures
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountRowTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var clicks = 0
    private val account = PostFixtures.nameless.copy(displayName = "Bot Account")
    private val handle = account.handle.toString()

    private fun show(shown: Author) {
        compose.setContent {
            WiredTheme {
                AccountRow(account = shown, onClick = { clicks++ })
            }
        }
    }

    @Test
    fun `shows the display name and the handle`() {
        show(account)

        compose.onNodeWithText("Bot Account", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(handle, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `shows the handle as the name when the display name is blank`() {
        show(account.copy(displayName = "  "))

        compose.onAllNodesWithText(handle, useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `draws a custom emoji in the display name as an image`() {
        val blobCat = CustomEmoji(shortcode = "blobcat", url = "https://wired.test/blobcat.png")
        show(account.copy(displayName = "Erin :blobcat:", emojis = listOf(blobCat)))

        compose.onNodeWithContentDescription(":blobcat:", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("blobcat", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `calls onClick once when tapped`() {
        show(account)

        compose.onNode(hasClickAction()).performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `is at least 48dp tall`() {
        show(account)

        compose.onNode(hasClickAction()).assertHeightIsAtLeast(48.dp)
    }
}
