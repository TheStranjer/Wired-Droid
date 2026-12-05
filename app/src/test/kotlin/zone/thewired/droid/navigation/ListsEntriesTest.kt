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
import zone.thewired.droid.ListTestDoubles.listMembersViewModelFactory
import zone.thewired.droid.ListTestDoubles.listsViewModelFactory
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.navigation.entries.homeEntry
import zone.thewired.droid.navigation.entries.listMembersEntry
import zone.thewired.droid.navigation.entries.listsEntry
import zone.thewired.droid.navigation.entries.profileEntry
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListsEntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val session = FakeAccountSession(account("1").key)

    /** Shows [key] through the home, lists, list members and profile entries. */
    private fun showEntry(key: NavKey) {
        val timelineFactory = timelineViewModelFactory()
        val listsFactory = listsViewModelFactory(session, compose.log)
        val membersFactory = listMembersViewModelFactory(session, "7", compose.log)
        val profileFactory = profileViewModelFactory("2")
        compose.setContent {
            val backStack = remember { mutableStateListOf(key) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            homeEntry(navigator, timelineFactory)
                            listsEntry(navigator, listsFactory, handle = "@ada@example.social")
                            listMembersEntry(navigator, membersFactory)
                            profileEntry(navigator, profileFactory)
                        },
                )
            }
        }
    }

    /** Waits until [text] is on the screen. */
    private fun waitForText(text: String) {
        compose.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = WAIT_MILLIS)
    }

    /** Opens the members of the list "friends" from the lists, and waits for its member. */
    private fun openFriends() {
        compose.waitUntilAtLeastOneExists(hasContentDescription("friends"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("friends").performClick()
        waitForText("Friend")
    }

    @Test
    fun `home opens list management`() {
        showEntry(Home("key"))
        waitForText("Hello timeline")
        compose.onNodeWithContentDescription("edit lists").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("friends"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> lists").assertIsDisplayed()
        compose.onNodeWithContentDescription("friends").assertIsDisplayed()
        compose.onNodeWithText("@ada@example.social").assertIsDisplayed()
    }

    @Test
    fun `a list opens its members`() {
        showEntry(Lists("key"))
        openFriends()
        compose.onNodeWithText("> friends").assertIsDisplayed()
        compose.onNodeWithText("Friend").assertIsDisplayed()
    }

    @Test
    fun `a member opens its profile`() {
        showEntry(Lists("key"))
        openFriends()
        compose.onNodeWithText("Friend").performClick()
        waitForText("Profile 2")
        compose.onNodeWithText("Profile 2").assertIsDisplayed()
    }

    @Test
    fun `back returns to the lists`() {
        showEntry(Lists("key"))
        openFriends()
        compose.onNodeWithContentDescription("back").performClick()
        waitForText("> lists")
        compose.onNodeWithText("> friends").assertDoesNotExist()
        compose.onNodeWithContentDescription("friends").assertIsDisplayed()
    }
}

/** How long a test lets a view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
