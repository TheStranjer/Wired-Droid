package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.entries.composeEntry
import zone.thewired.droid.navigation.entries.directMessagesEntry
import zone.thewired.droid.navigation.entries.homeEntry
import zone.thewired.droid.navigation.entries.mediaEntry
import zone.thewired.droid.navigation.entries.notificationsEntry
import zone.thewired.droid.navigation.entries.profileEntry
import zone.thewired.droid.navigation.entries.searchEntry
import zone.thewired.droid.navigation.entries.settingsEntry
import zone.thewired.droid.navigation.entries.signInEntry
import zone.thewired.droid.navigation.entries.threadEntry
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EntriesTest {
    @get:Rule
    val compose = createComposeRule()

    /** Shows [key] through every destination's entry. */
    private fun showEntry(key: NavKey) {
        val settingsFactory = settingsViewModelFactory()
        compose.setContent {
            val backStack = remember { mutableStateListOf(key) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            signInEntry(navigator)
                            homeEntry(navigator)
                            notificationsEntry(navigator)
                            searchEntry(navigator)
                            directMessagesEntry(navigator)
                            profileEntry(navigator)
                            threadEntry(navigator)
                            composeEntry(navigator)
                            settingsEntry(navigator, settingsFactory)
                            mediaEntry(navigator)
                        },
                )
            }
        }
    }

    /** Shows [key] and expects the placeholder titled [title]. */
    private fun assertShows(
        key: NavKey,
        title: String,
    ) {
        showEntry(key)
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText("not wired up yet").assertIsDisplayed()
    }

    @Test
    fun `sign in shows its placeholder`() = assertShows(SignIn, "> sign in")

    @Test
    fun `home shows its placeholder`() = assertShows(Home("a"), "> wired droid")

    @Test
    fun `notifications shows its placeholder`() = assertShows(Notifications("a"), "> notifications")

    @Test
    fun `search shows its placeholder`() = assertShows(Search("a"), "> search the fediverse")

    @Test
    fun `direct messages shows its placeholder`() = assertShows(DirectMessages("a"), "> messages")

    @Test
    fun `profile shows its placeholder`() = assertShows(Profile("a", "1"), "> profile")

    @Test
    fun `thread shows its placeholder`() = assertShows(Thread("a", "1"), "> thread")

    @Test
    fun `compose shows its placeholder`() = assertShows(Compose("a", null), "> compose")

    @Test
    fun `settings shows the settings screen`() {
        showEntry(Settings)
        compose.onNodeWithText("> theme").assertIsDisplayed()
    }

    @Test
    fun `media shows its placeholder`() = assertShows(Media("a", "1", 0), "> media")
}
