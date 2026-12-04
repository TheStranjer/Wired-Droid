package zone.thewired.droid.feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.feature.settings.SettingsTestDoubles.account
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the accounts screen draws and reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AccountsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val first = account("1")
    private val second = account("2")
    private val switches = mutableListOf<AccountKey>()
    private val signOuts = mutableListOf<AccountKey>()
    private var adds = 0
    private var state by mutableStateOf(AccountsUiState(listOf(first, second), first.key))

    private fun show(theme: ThemeName = ThemeName.Wired) {
        val actions =
            AccountsActions(
                onSwitch = { switches += it },
                onSignOut = { signOuts += it },
                onAdd = { adds++ },
            )
        compose.setContent {
            WiredTheme(theme) { AccountsScreen(state = state, actions = actions) }
        }
    }

    /** Taps the second account's sign-out button, which opens the dialog. */
    private fun askToSignOutSecond() {
        compose.onAllNodesWithContentDescription("sign out")[1].performClick()
    }

    /** Taps the dialog's button labelled [label]. */
    private fun tapInDialog(label: String) {
        compose.onNode(hasContentDescription(label) and hasAnyAncestor(isDialog())).performClick()
    }

    private fun captureList(theme: ThemeName) {
        show(theme)
        compose.onRoot().captureRoboImage()
    }

    private fun captureDialog(theme: ThemeName) {
        show(theme)
        askToSignOutSecond()
        compose.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `shows every account and marks the active one`() {
        show()

        compose.onNodeWithText("> accounts").assertIsDisplayed()
        compose.onNodeWithText("User 1").assertIsDisplayed()
        compose.onNodeWithText("@user1@example.social").assertIsDisplayed()
        compose.onNodeWithText("User 2").assertIsDisplayed()
        compose.onNodeWithText("@user2@example.social").assertIsDisplayed()
        compose.onAllNodesWithText("active").assertCountEquals(1)
        compose.onAllNodesWithText("[switch]").assertCountEquals(1)
        compose.onNode(isSelected() and hasAnyDescendant(hasText("User 1"))).assertExists()
        compose.onNode(isSelected() and hasAnyDescendant(hasText("User 2"))).assertDoesNotExist()
    }

    @Test
    fun `shows the handle for a blank name`() {
        state = AccountsUiState(listOf(first.copy(displayName = " ")), first.key)
        show()

        compose.onAllNodesWithText("@user1@example.social").assertCountEquals(2)
    }

    @Test
    fun `switches to another account`() {
        show()

        compose.onNodeWithText("[switch]").performClick()

        assertEquals(listOf(second.key), switches)
    }

    @Test
    fun `asks before signing out`() {
        show()

        askToSignOutSecond()

        compose.onNodeWithText("> sign out?").assertIsDisplayed()
        compose
            .onNode(hasText("@user2@example.social will be signed out", substring = true))
            .assertIsDisplayed()
        assertEquals(emptyList(), signOuts)
    }

    @Test
    fun `confirming signs the account out`() {
        show()
        askToSignOutSecond()

        tapInDialog("sign out")

        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(listOf(second.key), signOuts)
    }

    @Test
    fun `cancelling keeps the account`() {
        show()
        askToSignOutSecond()

        tapInDialog("cancel sign-out")

        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(emptyList(), signOuts)
    }

    @Test
    fun `stops asking when the account leaves`() {
        show()
        askToSignOutSecond()
        compose.onNode(isDialog()).assertExists()

        compose.runOnIdle { state = AccountsUiState(listOf(first), first.key) }

        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `offers to add an account`() {
        show()

        compose.onNodeWithText("[add account]").performClick()

        assertEquals(1, adds)
    }

    @Test
    fun `says when there are no accounts`() {
        state = AccountsUiState()
        show()

        compose.onNodeWithText("no accounts on this phone yet").assertIsDisplayed()
        compose.onNodeWithText("[add account]").assertIsDisplayed()
    }

    @Test
    fun `draws the accounts in the wired theme`() = captureList(ThemeName.Wired)

    @Test
    fun `draws the accounts in the lain theme`() = captureList(ThemeName.Lain)

    @Test
    fun `draws the accounts in the bnet theme`() = captureList(ThemeName.Bnet)

    @Test
    fun `draws the sign out dialog in the wired theme`() = captureDialog(ThemeName.Wired)

    @Test
    fun `draws the sign out dialog in the lain theme`() = captureDialog(ThemeName.Lain)

    @Test
    fun `draws the sign out dialog in the bnet theme`() = captureDialog(ThemeName.Bnet)
}
