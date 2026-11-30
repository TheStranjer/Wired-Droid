package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.shell.ShellUiState
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WiredDroidAppTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun show(state: ShellUiState = shellState(listOf(account("1")))) {
        compose.setContent {
            WiredTheme(state.themeName) {
                WiredDroidApp(state = state, onSwitchAccount = {}, onSignOut = {})
            }
        }
    }

    @Test
    fun `starts on the active account's home with the home tab marked`() {
        show()
        compose.onNodeWithText("> wired droid").assertIsDisplayed()
        compose.onNodeWithContentDescription("home").assertIsSelected()
    }

    @Test
    fun `each tab opens its screen and is marked`() {
        show()
        mapOf(
            "notifs" to "> notifications",
            "search" to "> search the fediverse",
            "dms" to "> messages",
            "me" to "> profile",
            "home" to "> wired droid",
        ).forEach { (tab, title) ->
            compose.onNodeWithContentDescription(tab).performClick()
            compose.onNodeWithText(title).assertIsDisplayed()
            compose.onNodeWithContentDescription(tab).assertIsSelected()
        }
    }
}
