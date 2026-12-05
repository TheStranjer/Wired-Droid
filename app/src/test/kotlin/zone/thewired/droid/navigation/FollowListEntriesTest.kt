package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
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
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.profile.FollowListKind
import zone.thewired.droid.navigation.entries.followListEntry
import zone.thewired.droid.navigation.entries.profileEntry
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FollowListEntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** The back stack of the entry shown by [showFollowers]. */
    private lateinit var shownStack: List<NavKey>

    /** Shows the followers of the account `1` through the follow list and profile entries. */
    private fun showFollowers() {
        val profileFactory = profileViewModelFactory()
        compose.setContent {
            val backStack = remember { mutableStateListOf<NavKey>(FollowList("a", "1", FollowListKind.Followers)) }
            val navigator = remember { Navigator(backStack) }
            shownStack = backStack
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            followListEntry(navigator, profileFactory)
                            profileEntry(navigator, profileFactory)
                        },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Friend"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `the follow list entry shows the accounts`() {
        showFollowers()
        compose.onNodeWithText("> followers").assertIsDisplayed()
        compose.onNodeWithText("Friend").assertIsDisplayed()
    }

    @Test
    fun `a tapped account opens its profile`() {
        showFollowers()
        compose.onNodeWithText("Friend").performClick()
        compose.runOnIdle { assertEquals(Profile("a", "2"), shownStack.last()) }
    }
}

/** How long a test lets a view model do its work on its own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
