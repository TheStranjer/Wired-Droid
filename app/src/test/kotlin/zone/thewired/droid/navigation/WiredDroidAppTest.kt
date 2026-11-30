package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.messagesViewModelFactory
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.TestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.searchViewModelFactory
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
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

    private val timelineFactory = timelineViewModelFactory()
    private val messagesFactory = messagesViewModelFactory()
    private val searchFactory = searchViewModelFactory()
    private val notificationsFactory = notificationsViewModelFactory()
    private val profileFactory = profileViewModelFactory()

    /** The bottom bar's button with this name; the timeline's own `home` button comes before it. */
    private fun tab(name: String) = compose.onAllNodesWithContentDescription(name).onLast()

    private fun show(state: ShellUiState = shellState(listOf(account("1")))) {
        compose.setContent {
            WiredTheme(state.themeName) {
                WiredDroidApp(
                    state = state,
                    onSwitchAccount = {},
                    onSignOut = {},
                    timelineViewModelFactory = timelineFactory,
                    messagesViewModelFactory = messagesFactory,
                    searchViewModelFactory = searchFactory,
                    notificationsViewModelFactory = notificationsFactory,
                    profileViewModelFactory = profileFactory,
                )
            }
        }
    }

    @Test
    fun `starts on the active account's home with the home tab marked`() {
        show()
        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        tab("home").assertIsSelected()
    }

    @Test
    fun `each tab opens its screen and is marked`() {
        show()
        mapOf(
            "notifs" to "Lain followed you",
            "search" to "accounts, #tags, posts…",
            "dms" to "Hello direct",
            "me" to "About me",
            "home" to "Hello timeline",
        ).forEach { (tab, title) ->
            tab(tab).performClick()
            compose.onNodeWithText(title).assertIsDisplayed()
            tab(tab).assertIsSelected()
        }
    }
}
