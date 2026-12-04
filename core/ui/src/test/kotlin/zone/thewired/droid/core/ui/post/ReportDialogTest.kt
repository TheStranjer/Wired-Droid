package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the dialog that asks why a post's author is reported. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h900dp")
class ReportDialogTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val post = SampleData.post("1")
    private val title = "> report ${post.author.handle}?"
    private val forward = "also send to ${post.author.handle.host}"
    private val sent = mutableListOf<Pair<String, Boolean>>()
    private var dismissals = 0
    private var theme by mutableStateOf(ThemeName.Wired)

    private fun show() {
        compose.setContent {
            WiredTheme(theme) {
                ReportDialog(
                    post = post,
                    onSend = { comment, isForwarded -> sent += comment to isForwarded },
                    onDismiss = { dismissals++ },
                )
            }
        }
    }

    private fun type(text: String) {
        compose.onNode(hasSetTextAction()).performTextInput(text)
    }

    private fun send() {
        compose.onNodeWithText("[send]").performClick()
    }

    @Test
    fun `shows the author, the comment field and the forward switch`() {
        show()

        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText("what is wrong (optional)").assertIsDisplayed()
        compose.onNodeWithText(forward).assertIsDisplayed().assertIsOff()
    }

    @Test
    fun `sends the comment and the forward choice`() {
        show()

        type("spam")
        compose.onNodeWithText(forward).performClick()
        compose.onNodeWithText(forward).assertIsOn()
        send()

        assertEquals(listOf("spam" to true), sent)
    }

    @Test
    fun `sends an empty comment, not forwarded`() {
        show()

        send()

        assertEquals(listOf("" to false), sent)
    }

    @Test
    fun `trims the comment`() {
        show()

        type("  rude  ")
        send()

        assertEquals(listOf("rude" to false), sent)
    }

    @Test
    fun `takes no more than the longest comment`() {
        show()
        val longest = "a".repeat(1000)

        type(longest)
        type("b")
        send()

        assertEquals(listOf(longest to false), sent)
    }

    @Test
    fun `cancel sends nothing`() {
        show()

        compose.onNodeWithText("[never mind]").performClick()

        assertEquals(1, dismissals)
        assertEquals(emptyList<Pair<String, Boolean>>(), sent)
    }

    @Test
    fun `the report dialog`() {
        show()

        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onNodeWithText(title).assertIsDisplayed()
            compose.onNode(isDialog()).captureRoboImage("build/outputs/roborazzi/ReportDialog_${next.name}.png")
        }
    }
}
