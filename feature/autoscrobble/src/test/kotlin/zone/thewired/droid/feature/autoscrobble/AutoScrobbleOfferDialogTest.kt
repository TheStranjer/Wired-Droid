package zone.thewired.droid.feature.autoscrobble

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the auto-scrobble offer draws and reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h900dp")
class AutoScrobbleOfferDialogTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val reports = mutableListOf<String>()

    private val question = AutoScrobbleOfferUiState(isShown = true)

    /** The account choice, between two accounts. */
    private val choice =
        AutoScrobbleOfferUiState(
            isShown = true,
            isChoosingAccounts = true,
            accounts =
                listOf(
                    AccountChoice(key = "one", handle = "@lain@wired.example", isChosen = true),
                    AccountChoice(key = "two", handle = "@alice@pleroma.example", isChosen = false),
                ),
        )

    private fun show(
        state: AutoScrobbleOfferUiState,
        theme: ThemeName = ThemeName.Wired,
    ) {
        val actions =
            AutoScrobbleOfferActions(
                onAccept = { reports += "accept" },
                onDecline = { reports += "decline" },
                onToggle = { reports += "toggle $it" },
                onConfirmAccounts = { reports += "confirm" },
                onBack = { reports += "back" },
                onDismiss = { reports += "dismiss" },
            )
        compose.setContent {
            WiredTheme(theme) { AutoScrobbleOfferDialog(state = state, actions = actions) }
        }
    }

    private fun capture(
        state: AutoScrobbleOfferUiState,
        theme: ThemeName,
    ) {
        show(state = state, theme = theme)
        compose.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `draws the question in the wired theme`() = capture(question, ThemeName.Wired)

    @Test
    fun `draws the question in the lain theme`() = capture(question, ThemeName.Lain)

    @Test
    fun `draws the question in the bnet theme`() = capture(question, ThemeName.Bnet)

    @Test
    fun `draws the account choice in the wired theme`() = capture(choice, ThemeName.Wired)

    @Test
    fun `reports yes and no`() {
        show(question)

        compose.onNodeWithText("> auto-scrobble?").assertIsDisplayed()
        compose.onNodeWithText("[yes]").performClick()
        compose.onNodeWithText("[no thanks]").performClick()

        assertEquals(listOf("accept", "decline"), reports)
    }

    @Test
    fun `ticks an account and confirms`() {
        show(choice)

        compose.onNodeWithText("which accounts should get your listens?").assertIsDisplayed()
        compose.onNodeWithText("@lain@wired.example").assertIsOn()
        compose.onNodeWithText("@alice@pleroma.example").assertIsOff().performClick()
        compose.onNodeWithText("[done]").performClick()

        assertEquals(listOf("toggle two", "confirm"), reports)
    }

    @Test
    fun `cannot confirm with no account`() {
        show(choice.copy(accounts = choice.accounts.map { it.copy(isChosen = false) }))

        compose.onNodeWithText("[done]").assertIsNotEnabled()
    }

    @Test
    fun `goes back`() {
        show(choice)

        compose.onNodeWithText("[back]").performClick()

        assertEquals(listOf("back"), reports)
    }
}
