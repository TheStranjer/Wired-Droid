package zone.thewired.droid.feature.settings

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeAccountRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.account
import zone.thewired.droid.feature.settings.SettingsTestDoubles.signOuts
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AccountsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val first = account("1")
    private val second = account("2")
    private val accounts = FakeAccountRepository(listOf(first, second))
    private var adds = 0

    // Lazy: the view model starts collecting as it is built, which must wait until the rule has set up.
    private val viewModel by lazy {
        // Unconfined: waiting on the Compose rule never runs what is only posted to the main looper.
        val scope = CoroutineScope(UnconfinedTestDispatcher())
        AccountsViewModel(
            accounts = accounts,
            signOuts = signOuts(accounts = accounts, scope = scope, log = compose.log),
            log = compose.log,
        )
    }

    private fun show() {
        compose.setContent {
            WiredTheme { AccountsRoute(viewModel = viewModel, onAddAccount = { adds++ }) }
        }
    }

    @Test
    fun `switches the active account`() {
        show()

        compose.onNodeWithText("[switch]").performClick()

        compose.waitUntil { accounts.activeAccount.value?.key == second.key }
    }

    @Test
    fun `signs an account out once confirmed`() {
        show()

        compose.onAllNodesWithContentDescription("sign out")[1].performClick()
        compose.onNode(hasContentDescription("sign out") and hasAnyAncestor(isDialog())).performClick()

        compose.waitUntil { accounts.accounts.value == listOf(first) }
        compose.onNodeWithText("User 2").assertDoesNotExist()
    }

    @Test
    fun `asks to add an account`() {
        show()

        compose.onNodeWithText("[add account]").performClick()
        compose.waitForIdle()

        assertEquals(1, adds)
    }
}
