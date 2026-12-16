package zone.thewired.droid.shell

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.Chat
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.EditProfile
import zone.thewired.droid.navigation.Home
import zone.thewired.droid.navigation.ImageView
import zone.thewired.droid.navigation.Media
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Scrobble
import zone.thewired.droid.navigation.Settings
import zone.thewired.droid.navigation.Tab
import zone.thewired.droid.navigation.Thread
import zone.thewired.droid.navigation.tabRoot
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ShellScaffoldTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val active = account("1")
    private val storageKey = active.key.storageKey
    private val tabLabels = listOf("home", "notifs", "search", "dms", "me")
    private val handle = "@user1@example.social"
    private val currentKey = mutableStateOf<NavKey>(Home(storageKey))

    private val backStack = mutableListOf<NavKey>(Home(storageKey))

    /** Matches whatever is drawn inside the notifications tab, in the unmerged tree. */
    private val inNotificationsTab =
        hasAnyAncestor(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasAnyDescendant(hasText("notifs")),
        )

    private fun show(
        fontScale: Float = 1f,
        unread: Int = 0,
        navigator: Navigator = Navigator(backStack),
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                WiredTheme {
                    ShellScaffold(
                        state = shellState(listOf(active)).copy(unreadNotifications = unread),
                        navigator = navigator,
                        currentKey = currentKey.value,
                        actions = AccountActions(onSwitchAccount = {}, onSignOut = {}),
                    ) {
                        Text("content")
                    }
                }
            }
        }
    }

    @Test
    fun `shows a notice`() {
        compose.setContent {
            val notices = remember { SnackbarHostState() }
            LaunchedEffect(Unit) { notices.showSnackbar("saved") }
            WiredTheme {
                ShellScaffold(
                    state = shellState(listOf(active)),
                    navigator = Navigator(backStack),
                    currentKey = currentKey.value,
                    actions = AccountActions(onSwitchAccount = {}, onSignOut = {}),
                    notices = notices,
                ) {
                    Text("content")
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("saved"))
    }

    @Test
    fun `shows the bars on home`() {
        show()
        compose.onNodeWithText("content").assertIsDisplayed()
        compose.onNodeWithText(handle).assertIsDisplayed()
        tabLabels.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `the account row says it switches accounts`() {
        show()
        compose
            .onNode(hasText(handle) and hasClickAction())
            .assert(
                SemanticsMatcher("click label is switch account") {
                    it.config[SemanticsActions.OnClick].label == "switch account"
                },
            )
    }

    @Test
    fun `the chevron is not read out`() {
        show()
        compose.onAllNodesWithText("▾").assertCountEquals(0)
    }

    @Test
    fun `draws every tab as a tab and marks only the current one selected`() {
        show()
        tabLabels.forEach {
            compose.onNodeWithText(it).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        }
        compose.onNodeWithText("home").assertIsSelected()
        tabLabels.drop(1).forEach { compose.onNodeWithText(it).assertIsNotSelected() }
    }

    @Test
    fun `switches to search when its tab is tapped`() {
        val navigator =
            Navigator(
                stacks = Tab.entries.associateWith { mutableListOf(tabRoot(it, active.key)) },
                selected = mutableStateOf(Tab.Home),
                menuStart = mutableStateOf(null),
            )
        show(navigator = navigator)
        compose.onNodeWithText("search").performClick()
        assertEquals(Tab.Search, navigator.currentTab)
    }

    @Test
    fun `marks the tab of a pushed screen`() {
        val thread = Thread(account = storageKey, postId = "1")
        val navigator =
            Navigator(
                stacks = Tab.entries.associateWith { mutableListOf(tabRoot(it, active.key)) },
                selected = mutableStateOf(Tab.Notifications),
                menuStart = mutableStateOf(null),
            )
        navigator.open(thread)
        currentKey.value = thread
        show(navigator = navigator)
        compose.onNodeWithText("notifs").assertIsSelected()
        compose.onNodeWithText("home").assertIsNotSelected()
    }

    @Test
    fun `no tab is selected on a menu screen and tapping one leaves it`() {
        val navigator =
            Navigator(
                stacks = Tab.entries.associateWith { mutableStateListOf(tabRoot(it, active.key)) },
                selected = mutableStateOf(Tab.Home),
                menuStart = mutableStateOf(null),
            )
        navigator.openFromMenu(Settings)
        compose.setContent {
            WiredTheme {
                ShellScaffold(
                    state = shellState(listOf(active)),
                    navigator = navigator,
                    currentKey = navigator.shown.last(),
                    actions = AccountActions(onSwitchAccount = {}, onSignOut = {}),
                ) {
                    Text(if (navigator.shown.last() == Settings) "settings screen" else "content")
                }
            }
        }
        compose.onNodeWithText("settings screen").assertIsDisplayed()
        tabLabels.forEach { compose.onNodeWithText(it).assertIsNotSelected() }
        compose.onNodeWithText("home").performClick()
        compose.onNodeWithText("home").assertIsSelected()
        compose.onNodeWithText("settings screen").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp")
    fun `shows all five tab labels at 130 percent font scale`() {
        show(fontScale = 1.3f)
        tabLabels.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    private fun assertNoOtherBadge(description: String) {
        compose.onAllNodesWithContentDescription(description, useUnmergedTree = true).assertCountEquals(1)
        compose
            .onAllNodes(hasContentDescription("unread", substring = true), useUnmergedTree = true)
            .assertCountEquals(1)
    }

    @Test
    fun `badges only the notifications tab with the unread count`() {
        show(unread = 3)
        compose.onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed().assert(inNotificationsTab)
        compose.onNodeWithContentDescription("3 unread", useUnmergedTree = true).assert(inNotificationsTab)
        compose.onNodeWithText("notifs").assertContentDescriptionEquals("3 unread")
        assertNoOtherBadge("3 unread")
    }

    @Test
    fun `caps the badge above ninety nine`() {
        show(unread = 120)
        compose.onNodeWithText("99+", useUnmergedTree = true).assertIsDisplayed().assert(inNotificationsTab)
        compose.onNodeWithText("120", useUnmergedTree = true).assertDoesNotExist()
        assertNoOtherBadge("120 unread")
    }

    @Test
    fun `shows no badge without unread notifications`() {
        show(unread = 0)
        compose.onNodeWithText("0", useUnmergedTree = true).assertDoesNotExist()
        compose
            .onAllNodes(hasContentDescription("unread", substring = true), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `hides the bars on the composer, profile editor, chat and media viewer`() {
        show()
        listOf(
            Compose(account = storageKey),
            EditProfile(account = storageKey),
            Chat(account = storageKey, chatId = "7"),
            Media(account = storageKey, postId = "9", index = 0),
            ImageView(url = "https://x.test/a.png", description = "Lain"),
        ).forEach { key ->
            compose.runOnIdle { currentKey.value = key }
            compose.onNodeWithText("content").assertIsDisplayed()
            tabLabels.forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
            compose.onAllNodesWithText(handle).assertCountEquals(0)
        }
    }

    @Test
    fun `hides the bars on the scrobble form`() {
        currentKey.value = Scrobble(account = "a", link = null)
        show()
        compose.onNodeWithText("content").assertIsDisplayed()
        compose.onAllNodesWithText("home").assertCountEquals(0)
    }
}
