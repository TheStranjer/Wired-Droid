package zone.thewired.droid.shell

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.TestDoubles.signInViewModelFactory
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.WiredDroidApp
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShellScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val state = mutableStateOf(shellState(accounts = emptyList()))
    private val switched = mutableListOf<AccountKey>()
    private val signedOut = mutableListOf<AccountKey>()
    private var refreshed = 0
    private val settingsFactory = settingsViewModelFactory()
    private val signInFactory = signInViewModelFactory()
    private val timelineFactory = timelineViewModelFactory()
    private val notificationsFactory = notificationsViewModelFactory()
    private val profileFactory = profileViewModelFactory()

    private fun show(initial: ShellUiState) {
        state.value = initial
        compose.setContent {
            WiredTheme(state.value.themeName) {
                WiredDroidApp(
                    state = state.value,
                    onSwitchAccount = { switched += it },
                    onSignOut = { signedOut += it },
                    onRefreshUnread = { refreshed++ },
                    settingsViewModelFactory = settingsFactory,
                    signInViewModelFactory = signInFactory,
                    timelineViewModelFactory = timelineFactory,
                    notificationsViewModelFactory = notificationsFactory,
                    profileViewModelFactory = profileFactory,
                )
            }
        }
    }

    private fun openSwitcher() {
        compose.onNodeWithText("@user1@example.social").performClick()
    }

    @Test
    fun `shows the home timeline between the bars for one account`() {
        show(shellState(listOf(account("1"))))
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.onNodeWithText("@user1@example.social").assertIsDisplayed()
        listOf("home", "notifs", "search", "dms", "me").forEach {
            compose.onAllNodesWithText(it).onLast().assertIsDisplayed()
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `badges the notifications tab in every theme`() {
        show(shellState(listOf(account("1"))).copy(unreadNotifications = 3))
        ThemeName.entries.forEach { theme ->
            compose.runOnIdle { state.value = state.value.copy(themeName = theme) }
            compose.onNodeWithContentDescription("3 unread", useUnmergedTree = true).assertIsDisplayed()
            compose.onRoot().captureRoboImage()
        }
    }

    @Test
    fun `shows the composer full screen without bars`() {
        val key = Compose(account = account("1").key.storageKey)
        compose.setContent {
            WiredTheme {
                ShellScaffold(
                    state = shellState(listOf(account("1"))),
                    navigator = Navigator(mutableListOf<NavKey>(key)),
                    currentKey = key,
                    actions = AccountActions(onSwitchAccount = {}, onSignOut = {}),
                ) {
                    Text("> new post")
                }
            }
        }
        compose.onNodeWithText("> new post").assertIsDisplayed()
        compose.onNodeWithText("home").assertDoesNotExist()
        compose.onNodeWithText("@user1@example.social").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `opens the account switcher with every account`() {
        show(shellState(listOf(account("1"), account("2"))))
        openSwitcher()
        compose.onNodeWithText("> @user1@example.social").assertIsDisplayed()
        compose.onNodeWithText("@user2@example.social", substring = true).assertIsDisplayed()
        compose.onNodeWithText("add account").assertIsDisplayed()
        compose.onNodeWithText("bookmarks").assertIsDisplayed()
        compose.onNodeWithText("sign out").assertIsDisplayed()
        compose.onNodeWithText("manage accounts").assertIsDisplayed()
        compose.onNodeWithText("settings").assertIsDisplayed()
        captureScreenRoboImage()
    }

    // Tall, so the button below the account's defaults is on screen.
    @Test
    @Config(qualifiers = "h900dp")
    fun `manage accounts opens the accounts screen`() {
        show(shellState(listOf(account("1"))))
        openSwitcher()
        compose.onNodeWithText("manage accounts").performClick()
        compose.onNodeWithText("> accounts").assertIsDisplayed()
        compose.onNodeWithText("[add account]").assertIsDisplayed()
    }

    // Tall, so the button below the account's defaults is on screen.
    @Test
    @Config(qualifiers = "h900dp")
    fun `the settings open the accounts screen`() {
        show(shellState(listOf(account("1"))))
        openSwitcher()
        compose.onNodeWithText("settings").performClick()
        compose.onNodeWithText("[manage accounts]").performClick()
        // The settings have an accounts heading too, so also check that they are gone.
        compose.onNodeWithText("> theme").assertDoesNotExist()
        compose.onNodeWithText("> accounts").assertIsDisplayed()
        compose.onNodeWithText("[add account]").assertIsDisplayed()
    }

    @Test
    fun `opening the switcher asks for fresh counts`() {
        show(shellState(listOf(account("1"), account("2"))))
        compose.waitForIdle()
        assertEquals(0, refreshed)
        openSwitcher()
        compose.waitForIdle()
        assertEquals(1, refreshed)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `the switcher badges each account with its unread count`() {
        val first = account("1")
        val second = account("2")
        val counts = mapOf(first.key to 2, second.key to 5)
        show(shellState(listOf(first, second)).copy(unreadNotifications = 2, unreadByAccount = counts))
        openSwitcher()
        compose.onNodeWithContentDescription("5 unread", useUnmergedTree = true).assertIsDisplayed()
        captureScreenRoboImage()
    }

    @Test
    fun `an account with no unread shows no badge`() {
        val second = account("2")
        show(shellState(listOf(account("1"), second)).copy(unreadByAccount = mapOf(second.key to 0)))
        openSwitcher()
        compose.onNodeWithText("add account").assertIsDisplayed()
        compose
            .onAllNodes(hasContentDescription("unread", substring = true), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `the switcher spells a large count as 99+`() {
        val second = account("2")
        show(shellState(listOf(account("1"), second)).copy(unreadByAccount = mapOf(second.key to 120)))
        openSwitcher()
        compose.onNodeWithText("99+", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `switches to the account that was tapped`() {
        val second = account("2")
        show(shellState(listOf(account("1"), second)))
        openSwitcher()
        compose.onNodeWithText("@user2@example.social", substring = true).performClick()
        assertEquals(listOf(second.key), switched)
        compose.onNodeWithText("add account").assertDoesNotExist()
    }

    @Test
    fun `signs the active account out after asking`() {
        val first = account("1")
        show(shellState(listOf(first, account("2"))))
        openSwitcher()
        compose.onNodeWithText("sign out").performClick()
        assertEquals(emptyList(), signedOut)
        compose.onNodeWithText("> sign out?").assertIsDisplayed()
        val body =
            "@user1@example.social will be signed out on this phone and on its server. " +
                "You can sign in again at any time."
        compose.onNodeWithText(body).assertIsDisplayed()
        compose.onNode(isDialog()).captureRoboImage()
        compose.onNodeWithContentDescription("sign out").performClick()
        assertEquals(listOf(first.key), signedOut)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `cancelling the sign-out keeps the account`() {
        show(shellState(listOf(account("1"), account("2"))))
        openSwitcher()
        compose.onNodeWithText("sign out").performClick()
        compose.onNodeWithContentDescription("cancel sign-out").performClick()
        assertEquals(emptyList(), signedOut)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `opens sign in from the switcher without bars`() {
        show(shellState(listOf(account("1"))))
        openSwitcher()
        compose.onNodeWithText("add account").performClick()
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        compose.onNodeWithText("home").assertDoesNotExist()
    }

    @Test
    fun `shows the signed-out banner and opens sign in again`() {
        show(shellState(listOf(account("1"))).copy(signedOut = account("1")))
        compose.onNodeWithText("signed out of @user1@example.social").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("sign in again").performClick()
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        compose.onNodeWithText("home").assertDoesNotExist()
        compose.onNodeWithText("signed out of @user1@example.social").assertDoesNotExist()
    }

    @Test
    fun `shows no banner on full-screen screens`() {
        val key = Compose(account = account("1").key.storageKey)
        compose.setContent {
            WiredTheme {
                ShellScaffold(
                    state = shellState(listOf(account("1"))).copy(signedOut = account("1")),
                    navigator = Navigator(mutableListOf<NavKey>(key)),
                    currentKey = key,
                    actions = AccountActions(onSwitchAccount = {}, onSignOut = {}),
                ) {
                    Text("> new post")
                }
            }
        }
        compose.onNodeWithText("> new post").assertIsDisplayed()
        compose.onNodeWithText("signed out of @user1@example.social").assertDoesNotExist()
        compose.onNodeWithContentDescription("sign in again").assertDoesNotExist()
    }

    @Test
    fun `opens the settings from the switcher`() {
        show(shellState(listOf(account("1"))))
        openSwitcher()
        compose.onNodeWithText("settings").performClick()
        compose.onNodeWithText("> theme").assertIsDisplayed()
    }

    @Test
    fun `shows the sign in screen without bars when signed out`() {
        show(shellState(accounts = emptyList()))
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        compose.onNodeWithText("home").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows only the background while loading`() {
        show(shellState(accounts = emptyList()).copy(isLoading = true))
        compose.onNodeWithText("> connect to your server").assertDoesNotExist()
        compose.onNodeWithText("home").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `starts over at the new account's home when the active account changes`() {
        val second = account("2")
        show(shellState(listOf(account("1"), second)))
        compose.onNodeWithText("notifs").performClick()
        compose.onNodeWithText("Lain followed you").assertIsDisplayed()
        compose.runOnIdle { state.value = state.value.copy(active = second) }
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        compose.onNodeWithText("@user2@example.social").assertIsDisplayed()
    }

    @Test
    fun `goes back to sign in when the last account is signed out`() {
        show(shellState(listOf(account("1"))))
        compose.runOnIdle { state.value = state.value.copy(accounts = emptyList(), active = null) }
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
    }
}
