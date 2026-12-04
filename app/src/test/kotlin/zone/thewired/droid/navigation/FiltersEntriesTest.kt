package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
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
import zone.thewired.droid.FilterTestDoubles.filterEditorViewModelFactory
import zone.thewired.droid.FilterTestDoubles.filtersViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.settingsViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.navigation.entries.filterEditorEntry
import zone.thewired.droid.navigation.entries.filtersEntry
import zone.thewired.droid.navigation.entries.settingsEntry
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersEntriesTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val session = FakeAccountSession(account("1").key, Capabilities(setOf(Capability.FilterGroups)))

    /** Shows [key], over [root] when given, through the settings' and the filters' entries. */
    private fun showEntry(
        key: NavKey,
        root: NavKey? = null,
        activeAccount: String? = null,
        handle: String? = null,
        filterId: String? = null,
    ) {
        val settingsFactory = settingsViewModelFactory()
        val filtersFactory = filtersViewModelFactory(session, compose.log)
        val editorFactory = filterEditorViewModelFactory(session, filterId, compose.log)
        compose.setContent {
            val backStack = remember { mutableStateListOf(*listOfNotNull(root, key).toTypedArray()) }
            val navigator = remember { Navigator(backStack) }
            WiredTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryProvider =
                        entryProvider<NavKey> {
                            settingsEntry(navigator, settingsFactory, activeAccount)
                            filtersEntry(navigator, filtersFactory, handle)
                            filterEditorEntry(navigator, editorFactory)
                        },
                )
            }
        }
    }

    /** Waits for the filter "spoilers" to arrive in the list. */
    private fun waitForFilters() {
        compose.waitUntilAtLeastOneExists(hasText("spoilers"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `settings opens the active account's filters`() {
        showEntry(Settings, activeAccount = "key")
        compose.onNodeWithContentDescription("content filters").performScrollTo().performClick()
        waitForFilters()
        compose.onNodeWithText("spoilers").assertIsDisplayed()
    }

    @Test
    fun `settings without an active account offers no filters`() {
        showEntry(Settings)
        compose.onNodeWithText("> theme").assertIsDisplayed()
        compose.onNodeWithContentDescription("content filters").assertDoesNotExist()
    }

    @Test
    fun `the filter list opens the editor for a new filter`() {
        showEntry(Filters("key"))
        waitForFilters()
        compose.onNodeWithContentDescription("add filter").performClick()
        compose.onNodeWithText("> new filter").assertIsDisplayed()
    }

    @Test
    fun `the filter list opens the editor for a filter`() {
        showEntry(Filters("key"), filterId = "12")
        waitForFilters()
        compose.onNodeWithContentDescription("edit").performClick()
        compose.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("spoilers"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> edit filter").assertIsDisplayed()
        compose.onNode(hasSetTextAction() and hasText("spoilers")).assertIsDisplayed()
    }

    @Test
    fun `the editor goes back when cancelled`() {
        showEntry(FilterEditor("key"), root = Filters("key"))
        compose.onNodeWithText("> new filter").assertIsDisplayed()
        compose.onNodeWithContentDescription("back").performClick()
        waitForFilters()
        compose.onNodeWithText("> new filter").assertDoesNotExist()
        compose.onNodeWithText("spoilers").assertIsDisplayed()
    }

    @Test
    fun `the filter list shows the handle`() {
        showEntry(Filters("key"), handle = "@ada@example.social")
        compose.onNodeWithText("@ada@example.social").assertIsDisplayed()
    }
}

/** How long a test lets a view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
