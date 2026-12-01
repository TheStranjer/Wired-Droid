package zone.thewired.droid.feature.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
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
import zone.thewired.droid.core.protocol.ServerSoftware
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class SignInScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val field = TextFieldState()
    private var connectCount = 0

    private fun show(
        state: SignInUiState = SignInUiState(),
        theme: ThemeName = ThemeName.Wired,
    ) {
        compose.setContent {
            WiredTheme(theme) {
                SignInScreen(
                    state = state,
                    address = field,
                    onConnect = { connectCount++ },
                )
            }
        }
    }

    private fun capture(state: SignInUiState) {
        show(state)
        compose.onRoot().captureRoboImage()
    }

    /** Puts [text] in the field and returns the state with [status]. */
    private fun blank(
        text: String,
        status: SignInStatus = SignInStatus.Idle,
    ): SignInUiState {
        field.setTextAndPlaceCursorAtEnd(text)
        return SignInUiState(status = status)
    }

    /** Puts an address in the field and returns the state with [status]. */
    private fun typed(status: SignInStatus): SignInUiState = blank(text = "example.social", status = status)

    @Test
    fun `draws the idle screen in the wired theme`() = capture(SignInUiState())

    @Test
    fun `draws the idle screen in the lain theme`() {
        show(theme = ThemeName.Lain)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the idle screen in the bnet theme`() {
        show(theme = ThemeName.Bnet)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws waiting for the browser in the wired theme`() = capture(typed(SignInStatus.WaitingForBrowser))

    @Test
    fun `draws waiting for the browser in the lain theme`() {
        show(typed(SignInStatus.WaitingForBrowser), ThemeName.Lain)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws waiting for the browser in the bnet theme`() {
        show(typed(SignInStatus.WaitingForBrowser), ThemeName.Bnet)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws checking`() = capture(typed(SignInStatus.Checking))

    @Test
    fun `draws an invalid address`() = capture(blank(text = "not a server!", status = SignInStatus.InvalidAddress))

    @Test
    fun `draws an unsupported server for both reasons`() =
        capture(typed(SignInStatus.Unsupported(listOf(unknownSoftware, tooOld))))

    @Test
    fun `draws a failure`() = capture(typed(SignInStatus.Failed(SessionError.Network(detail = "connection reset"))))

    @Test
    fun `shows the header, the field and the button`() {
        show()
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        compose.onNodeWithText("server").assertIsDisplayed()
        compose.onNodeWithContentDescription("connect").assertIsDisplayed()
    }

    @Test
    fun `shows what to type without focusing the field`() {
        show()
        compose
            .onNodeWithText("the address of the server your account is on, like example.social")
            .assertIsDisplayed()
    }

    @Test
    fun `tells newcomers to create an account first`() {
        show()
        val sentence = "new to the fediverse? create an account on a server’s website first, then connect to it here"
        compose.onNodeWithText(sentence).assertIsDisplayed()
    }

    @Test
    fun `shows the waiting line while the browser is open`() {
        show(typed(SignInStatus.WaitingForBrowser))
        compose
            .onNodeWithText("finish signing in with your browser; if it doesn’t bring you back, connect again")
            .assertIsDisplayed()
    }

    @Test
    fun `can connect again while waiting for the browser`() {
        show(typed(SignInStatus.WaitingForBrowser))
        compose.onNodeWithContentDescription("connect").assertIsEnabled().performClick()
        assertEquals(1, connectCount)
    }

    @Test
    fun `shows the checking line`() {
        show(typed(SignInStatus.Checking))
        compose.onNodeWithText("checking what the server runs…").assertIsDisplayed()
    }

    @Test
    fun `shows the invalid line`() {
        show(typed(SignInStatus.InvalidAddress))
        compose.onNodeWithText("that doesn’t look like a server address").assertIsDisplayed()
    }

    @Test
    fun `shows one line for each unsupported reason`() {
        val unreachable = UnsupportedReason.Unreachable(detail = "timeout")
        show(typed(SignInStatus.Unsupported(listOf(unknownSoftware, tooOld, unreachable))))
        compose.onNodeWithText("gnusocial isn’t supported yet").assertIsDisplayed()
        compose.onNodeWithText("mastodon 3.0 is too old; 4.2 or newer is needed").assertIsDisplayed()
        compose.onNodeWithText("couldn’t reach that server").assertIsDisplayed()
    }

    @Test
    fun `shows the detail of a network failure`() {
        show(typed(SignInStatus.Failed(SessionError.Network(detail = "connection reset"))))
        compose.onNodeWithText("sign-in failed: connection reset").assertIsDisplayed()
    }

    @Test
    fun `shows the message of a server failure or its status without one`() {
        show(typed(SignInStatus.Failed(SessionError.Server(status = 503, message = "overloaded"))))
        compose.onNodeWithText("sign-in failed: overloaded").assertIsDisplayed()
    }

    @Test
    fun `shows the status of a server failure without a message`() {
        show(typed(SignInStatus.Failed(SessionError.Server(status = 503, message = ""))))
        compose.onNodeWithText("sign-in failed: 503").assertIsDisplayed()
    }

    @Test
    fun `shows the kind of any other failure`() {
        show(typed(SignInStatus.Failed(SessionError.Unauthorized)))
        compose.onNodeWithText("sign-in failed: Unauthorized").assertIsDisplayed()
    }

    @Test
    fun `keeps exactly what is typed and enables connecting`() {
        show(SignInUiState(status = SignInStatus.Idle))
        compose.onNodeWithContentDescription("connect").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("wired1.test")
        assertEquals("wired1.test", field.text.toString())
        compose.onNode(hasSetTextAction() and hasText("wired1.test")).assertIsDisplayed()
        compose.onNodeWithContentDescription("connect").assertIsEnabled()
    }

    @Test
    fun `reports connecting from the button`() {
        show(typed(SignInStatus.Idle))
        compose.onNodeWithContentDescription("connect").assertIsEnabled().performClick()
        assertEquals(1, connectCount)
    }

    @Test
    fun `reports connecting from the keyboard's go key`() {
        show(typed(SignInStatus.Idle))
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals(1, connectCount)
    }

    @Test
    fun `cannot connect without an address`() {
        show(blank(text = "  "))
        compose.onNodeWithContentDescription("connect").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals(0, connectCount)
    }

    @Test
    fun `cannot connect while checking`() {
        show(typed(SignInStatus.Checking))
        compose.onNodeWithContentDescription("connect").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals(0, connectCount)
    }

    private companion object {
        val unknownSoftware = UnsupportedReason.UnknownSoftware(ServerSoftware(name = "gnusocial", version = "1.0"))
        val tooOld = UnsupportedReason.SoftwareTooOld(ServerSoftware(name = "mastodon", version = "3.0"), "4.2")
    }
}
