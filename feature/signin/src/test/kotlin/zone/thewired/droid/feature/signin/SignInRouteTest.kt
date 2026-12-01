package zone.thewired.droid.feature.signin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.signin.SignInTestDoubles.FakeStarter
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class SignInRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val opened = mutableListOf<String>()

    private fun show(starter: FakeStarter) {
        val viewModel = SignInViewModel(starter, compose.log, SavedStateHandle())
        compose.setContent {
            WiredTheme { SignInRoute(onOpenBrowser = { opened += it }, viewModel = viewModel) }
        }
    }

    private fun connectTo(address: String) {
        compose.onNode(hasSetTextAction()).performTextInput(address)
        compose.onNodeWithContentDescription("connect").performClick()
    }

    @Test
    fun `opens the browser at the address the starter returns`() {
        val starter = FakeStarter(result = BeginResult.OpenBrowser(url = "https://example.social/authorize"))
        show(starter)
        connectTo("example.social")
        compose.waitUntil { opened.isNotEmpty() }
        assertEquals(listOf("https://example.social/authorize"), opened)
    }

    @Test
    fun `shows the checking line while the server is checked`() {
        val starter = FakeStarter(gate = CompletableDeferred())
        show(starter)
        connectTo("example.social")
        compose.onNodeWithText("checking what the server runs…").assertIsDisplayed()
    }

    @Test
    fun `shows that an address is invalid`() {
        show(FakeStarter())
        connectTo("not a server!")
        compose.onNodeWithText("that doesn’t look like a server address").assertIsDisplayed()
    }

    @Test
    fun `shows why the sign in failed`() {
        show(FakeStarter(result = BeginResult.Failed(SessionError.Network(detail = "connection reset"))))
        connectTo("example.social")
        compose.waitUntilAtLeastOneExists(hasText("sign-in failed: connection reset"))
        assertEquals(emptyList<String>(), opened)
    }
}
