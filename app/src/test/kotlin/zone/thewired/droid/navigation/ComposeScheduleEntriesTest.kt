package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.ComposeTestDoubles.composeViewModelFactory
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.navigation.entries.composeEntry
import zone.thewired.droid.navigation.entries.homeEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the Compose destination hands on after a post is scheduled rather than sent. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w360dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComposeScheduleEntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val published = mutableListOf<Post>()
    private val notices = mutableListOf<String>()

    /** Shows the home timeline with the composer's entry to open from it. */
    private fun showHome() {
        val composeFactory = composeViewModelFactory()
        val timelineFactory = timelineViewModelFactory()
        compose.setContent {
            val backStack = remember { mutableStateListOf<NavKey>(Home("a")) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            homeEntry(navigator, timelineFactory)
                            composeEntry(
                                navigator = navigator,
                                factory = composeFactory,
                                onPublished = { _, post -> published += post },
                                onNotice = { notices += it },
                            )
                        },
                )
            }
        }
    }

    @Test
    fun `a scheduled post closes the composer without handing on a post`() {
        showHome()
        compose.onNodeWithContentDescription("post").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Hello later")
        compose.onNodeWithContentDescription("schedule").performClick()
        compose.onNodeWithContentDescription("next").performClick()
        compose.onNodeWithContentDescription("set").performClick()
        compose.onNodeWithContentDescription("send later").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { notices.isNotEmpty() }
        assertTrue(notices.single().startsWith("scheduled for "))
        assertEquals(emptyList(), published)
    }
}

/** How long a test lets a view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
