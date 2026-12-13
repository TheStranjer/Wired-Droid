package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.TestDoubles.signInViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.entries.accountsEntry
import zone.thewired.droid.navigation.entries.settingsEntry
import zone.thewired.droid.navigation.entries.signInEntry
import zone.thewired.droid.signin.BrowserLauncher
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountsEntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** Shows [key] through the settings', the accounts' and the sign-in entries, with one signed-in account. */
    private fun showEntry(key: NavKey) {
        val settingsFactory = settingsViewModelFactory(listOf(account("1")))
        val signInFactory = signInViewModelFactory()
        compose.setContent {
            val backStack = remember { mutableStateListOf(key) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            settingsEntry(navigator, settingsFactory)
                            accountsEntry(navigator, settingsFactory)
                            signInEntry(BrowserLauncher { _, _ -> }, signInFactory)
                        },
                )
            }
        }
    }

    @Test
    fun `settings open the accounts screen`() {
        showEntry(Settings)
        compose.onNodeWithText("[manage accounts]").performClick()
        compose.onNodeWithText("@user1@example.social").assertIsDisplayed()
    }

    @Test
    fun `accounts shows the signed-in accounts`() {
        showEntry(Accounts)
        compose.onNodeWithText("> accounts").assertIsDisplayed()
        compose.onNodeWithText("@user1@example.social").assertIsDisplayed()
    }

    // Tall, so the button below the account's defaults is on screen.
    @Test
    @Config(qualifiers = "h900dp")
    fun `the accounts screen opens sign in to add an account`() {
        showEntry(Accounts)
        compose.onNodeWithText("[add account]").performClick()
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
    }
}
