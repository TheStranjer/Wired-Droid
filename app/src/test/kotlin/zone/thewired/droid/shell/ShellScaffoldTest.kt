package zone.thewired.droid.shell

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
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
import zone.thewired.droid.navigation.Home
import zone.thewired.droid.navigation.Media
import zone.thewired.droid.navigation.Navigator
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ShellScaffoldTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val active = account("1")
    private val storageKey = active.key.storageKey
    private val tabLabels = listOf("[home]", "[notifs]", "[search]", "[dms]", "[me]")
    private val handle = "@user1@example.social"
    private val currentKey = mutableStateOf<NavKey>(Home(storageKey))

    private fun show() {
        compose.setContent {
            WiredTheme {
                ShellScaffold(
                    state = shellState(listOf(active)),
                    navigator = Navigator(mutableListOf(currentKey.value)),
                    currentKey = currentKey.value,
                    actions = AccountActions(onSwitchAccount = {}, onSignOut = {}),
                ) {
                    Text("content")
                }
            }
        }
    }

    @Test
    fun `shows the bars on home`() {
        show()
        compose.onNodeWithText("content").assertIsDisplayed()
        compose.onNodeWithText(handle).assertIsDisplayed()
        tabLabels.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `hides the bars on the composer, chat and media viewer`() {
        show()
        listOf(
            Compose(account = storageKey),
            Chat(account = storageKey, chatId = "7"),
            Media(account = storageKey, postId = "9", index = 0),
        ).forEach { key ->
            compose.runOnIdle { currentKey.value = key }
            compose.onNodeWithText("content").assertIsDisplayed()
            tabLabels.forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
            compose.onAllNodesWithText(handle).assertCountEquals(0)
        }
    }
}
