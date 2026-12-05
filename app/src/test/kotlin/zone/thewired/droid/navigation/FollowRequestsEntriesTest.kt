package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.FollowRequestTestDoubles.followRequestsViewModelFactory
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.entries.followRequestsEntry
import zone.thewired.droid.navigation.entries.notificationsEntry
import zone.thewired.droid.navigation.entries.profileEntry
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FollowRequestsEntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** Shows [key] through the notifications', the follow requests' and the profile's entries. */
    private fun showEntry(key: NavKey) {
        val notificationsFactory = notificationsViewModelFactory()
        val followRequestsFactory = followRequestsViewModelFactory()
        val profileFactory = profileViewModelFactory()
        compose.setContent {
            val backStack = remember { mutableStateListOf(key) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            notificationsEntry(navigator, notificationsFactory)
                            followRequestsEntry(navigator, followRequestsFactory)
                            profileEntry(navigator, profileFactory)
                        },
                )
            }
        }
    }

    /** Waits for the account that asks to follow, "Lain", to arrive in the list. */
    private fun waitForRequests() {
        compose.waitUntilAtLeastOneExists(hasText("Lain"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `follow requests shows the accounts that wait`() {
        showEntry(FollowRequests("a"))
        waitForRequests()
        compose.onNodeWithText("Lain").assertIsDisplayed()
    }

    @Test
    fun `a waiting account opens its profile`() {
        showEntry(FollowRequests("a"))
        waitForRequests()
        // The name itself, not the middle of the row, where the answer buttons may be.
        compose.onNodeWithText("Lain", useUnmergedTree = true).performClick()
        compose.onNodeWithText("About me").assertIsDisplayed()
    }

    @Test
    fun `the follows filter of the notifications opens the follow requests`() {
        showEntry(Notifications("a"))
        compose.waitUntilAtLeastOneExists(hasContentDescription("follows"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("follows").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(
            hasContentDescription("waiting follow requests"),
            timeoutMillis = WAIT_MILLIS,
        )
        compose.onNodeWithContentDescription("waiting follow requests").performClick()
        waitForRequests()
        compose.onNodeWithText("Lain").assertIsDisplayed()
    }
}

/** How long a test lets a view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
