package zone.thewired.droid.shell

import android.app.Application
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.Accounts
import zone.thewired.droid.navigation.Bookmarks
import zone.thewired.droid.navigation.Home
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Settings
import zone.thewired.droid.navigation.SignIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class AccountSwitcherTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val active = account("1")
    private val backStack = mutableListOf<NavKey>(Home(active.key.storageKey))
    private val navigator = Navigator(backStack)
    private var dismissals = 0

    private fun show(state: ShellUiState) {
        compose.setContent {
            WiredTheme {
                AccountSwitcher(
                    state = state,
                    navigator = navigator,
                    actions = AccountActions(onSwitchAccount = {}, onSignOut = {}),
                    menu = SwitcherMenu(isOpen = true, onDismiss = { dismissals++ }),
                    onSignOutRequest = {},
                )
            }
        }
    }

    @Test
    fun `the menu opens the active account's bookmarks`() {
        show(shellState(listOf(active, account("2"))))
        compose.onNodeWithText("bookmarks").performClick()
        assertEquals<NavKey>(Bookmarks(account = active.key.storageKey), backStack.last())
        assertEquals(1, dismissals)
    }

    @Test
    fun `the menu opens settings outside the tabs`() {
        show(shellState(listOf(active)))
        compose.onNodeWithText("settings").performClick()
        assertEquals<NavKey>(Settings, backStack.last())
        assertTrue(navigator.isMenuOpen)
    }

    @Test
    fun `the menu opens adding and managing accounts outside the tabs`() {
        show(shellState(listOf(active)))
        compose.onNodeWithText("add account").performClick()
        assertEquals<NavKey>(SignIn, backStack.last())
        compose.onNodeWithText("manage accounts").performClick()
        assertEquals(listOf(Home(active.key.storageKey), Accounts), backStack)
        assertTrue(navigator.isMenuOpen)
    }

    @Test
    fun `no bookmarks without an active account`() {
        show(shellState(accounts = emptyList()))
        compose.onNodeWithText("add account").assertExists()
        compose.onNodeWithText("bookmarks").assertDoesNotExist()
    }
}
