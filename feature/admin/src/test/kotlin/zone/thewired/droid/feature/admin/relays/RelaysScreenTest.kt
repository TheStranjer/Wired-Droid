package zone.thewired.droid.feature.admin.relays

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

/** The label of the field a relay's address is typed into. */
private const val FIELD = "relay address, like https://relay.example/actor"

/** The box that forces an unfollow. */
private const val FORCE = "even if the relay does not answer"

/** The question asked about the accepted relay. */
private const val QUESTION = "> unfollow https://relay.example/actor?"

/** Tests what the relays screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class RelaysScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** What the screen is shown. */
    private var shown by mutableStateOf(RelaysUiState())

    /** Actions that record what they are asked. */
    private val actions =
        RelaysActions(
            onBack = { asked += "back" },
            onRetry = { asked += "retry" },
            onFollow = { asked += "follow" },
            onUnfollow = { relay, isForced -> asked += "unfollow ${relay.actor} $isForced" },
            onDismissError = { asked += "dismiss" },
        )

    /** Shows the screen as [state] holds it. */
    private fun show(state: RelaysUiState = RelaysUiState(relays = RelaysFixtures.relays, isLoading = false)) {
        shown = state
        val address = TextFieldState()
        compose.setContent {
            WiredTheme {
                RelaysScreen(account = "@lain@wired.example", state = shown, address = address, actions = actions)
            }
        }
    }

    /** Shows the accepted relay alone, so there is one unfollow button. */
    private fun showOne() {
        show(RelaysUiState(relays = listOf(RelaysFixtures.accepted), isLoading = false))
    }

    /** Presses the button labelled [label] inside the open question. */
    private fun answer(label: String) {
        compose.onNode(hasText(label) and hasAnyAncestor(isDialog())).performClick()
    }

    @Test
    fun `shows each relay and whether it accepted`() {
        show()
        compose.onNodeWithText("> relays").assertIsDisplayed()
        compose.onNodeWithText("https://relay.example/actor").assertIsDisplayed()
        compose.onNodeWithText("[following]").assertIsDisplayed()
        compose.onNodeWithText("https://pending.example/relay").assertIsDisplayed()
        compose.onNodeWithText("[waiting for the relay]").assertIsDisplayed()
        compose.onNodeWithText("this server follows no relays.").assertDoesNotExist()
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }

    @Test
    fun `follow waits for an address`() {
        show()
        compose.onNodeWithText("[follow]").assertIsNotEnabled()
        compose.onNodeWithText(FIELD).performTextInput("relay.example")
        compose.onNodeWithText("[follow]").assertIsEnabled().performClick()
        compose.onNodeWithText(FIELD).performImeAction()
        assertEquals(listOf("follow", "follow"), asked)
    }

    @Test
    fun `unfollowing asks first and can be forced`() {
        showOne()
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNodeWithText(QUESTION).assertIsDisplayed()
        compose.onNodeWithText("posts from it stop arriving.").assertIsDisplayed()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText(QUESTION).assertDoesNotExist()
        assertEquals(emptyList<String>(), asked)
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNodeWithText(FORCE).performClick()
        answer("[unfollow]")
        compose.onNodeWithText(QUESTION).assertDoesNotExist()
        assertEquals(listOf("unfollow https://relay.example/actor true"), asked)
    }

    @Test
    fun `an unforced unfollow says so`() {
        showOne()
        compose.onNodeWithText("[unfollow]").performClick()
        answer("[unfollow]")
        assertEquals(listOf("unfollow https://relay.example/actor false"), asked)
    }

    @Test
    fun `the force box starts empty every time`() {
        showOne()
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNodeWithText(FORCE).performClick()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNodeWithText(FORCE).assertIsOff()
    }

    @Test
    fun `a failed load offers a retry`() {
        show(RelaysUiState(isLoading = false, error = SessionError.Forbidden))
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText("[retry]").performClick()
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(listOf("retry", "dismiss"), asked)
    }

    @Test
    fun `a failed change keeps the list and offers no retry`() {
        show(RelaysUiState(relays = RelaysFixtures.relays, isLoading = false, error = SessionError.Forbidden))
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText("[retry]").assertDoesNotExist()
    }

    @Test
    fun `an empty list says so`() {
        show(RelaysUiState(isLoading = false))
        compose.onNodeWithText("this server follows no relays.").assertIsDisplayed()
    }

    @Test
    fun `a loading screen does not call the list empty`() {
        show(RelaysUiState())
        compose.onNodeWithText("this server follows no relays.").assertDoesNotExist()
    }

    @Test
    fun `buttons wait while busy`() {
        show(RelaysUiState(relays = listOf(RelaysFixtures.accepted), isLoading = false, isBusy = true))
        compose.onNodeWithText(FIELD).performTextInput("relay.example")
        compose.onNodeWithText("[follow]").assertIsNotEnabled()
        compose.onNodeWithText("[unfollow]").assertIsNotEnabled()
    }
}
