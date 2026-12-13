package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.TimelineTestDoubles
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.navigation.entries.homeEntry
import kotlin.test.Test

/** What the home destination opens on. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeEntryTest {
    /** Shows the screen and prints what was on it when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `the home screen opens on the account's default timeline`() {
        val defaults = TimelineTestDoubles.FakeDefaultTimelines(DefaultTimeline.Local)
        val timelineFactory = timelineViewModelFactory(defaults = defaults)
        compose.setContent {
            val backStack = remember { mutableStateListOf<NavKey>(Home("a")) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider = entryProvider<NavKey> { homeEntry(navigator, timelineFactory) },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasContentDescription("local") and isSelected(), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("local").assertIsSelected()
    }
}

/** How long a test lets a view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
