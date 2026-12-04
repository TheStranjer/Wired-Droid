package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.composetesting.WiredComposeRule
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class TabNavigationTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = account("1").key
    private val thread = Thread(account = key.storageKey, postId = "1")
    private var captured: Navigator? = null

    /** A screen that names its [destination] and counts its own clicks in saved state. */
    @Composable
    private fun Counter(destination: NavKey) {
        var count by rememberSaveable { mutableIntStateOf(0) }
        Text(
            text = "${destination::class.simpleName.orEmpty()} $count",
            modifier = Modifier.clickable { count++ },
        )
    }

    private fun show() {
        compose.setContent {
            val navigator = rememberTabNavigator(key)
            SideEffect { captured = navigator }
            NavDisplay(
                entries =
                    rememberShownEntries(navigator = navigator) { destination ->
                        NavEntry(destination) { Counter(destination) }
                    },
                onBack = navigator::back,
            )
        }
    }

    private fun navigate(move: Navigator.() -> Unit) {
        compose.runOnIdle { checkNotNull(captured).move() }
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performClick()
    }

    @Test
    fun `keeps a hidden tab's screen state`() {
        show()
        click("Home 0")
        click("Home 1")
        navigate { switchTab(Tab.Notifications) }
        compose.onNodeWithText("Notifications 0").assertIsDisplayed()
        navigate { switchTab(Tab.Home) }
        compose.onNodeWithText("Home 2").assertIsDisplayed()
    }

    @Test
    fun `gives the same screen in two tabs two states`() {
        show()
        navigate { open(thread) }
        navigate { switchTab(Tab.Notifications) }
        navigate { open(thread) }
        click("Thread 0")
        compose.onNodeWithText("Thread 1").assertIsDisplayed()
        navigate { switchTab(Tab.Home) }
        compose.onNodeWithText("Thread 0").assertIsDisplayed()
    }
}
