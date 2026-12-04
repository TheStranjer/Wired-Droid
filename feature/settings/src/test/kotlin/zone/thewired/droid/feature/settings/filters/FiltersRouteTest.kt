package zone.thewired.droid.feature.settings.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.settings.filters.FilterFixtures.politics
import zone.thewired.droid.feature.settings.filters.FilterFixtures.spoilers
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.FilterGroups)))
    private var isShown by mutableStateOf(true)
    private val factory =
        viewModelFactory {
            initializer {
                FiltersViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
            }
        }

    @Composable
    private fun Route() {
        WiredTheme {
            FiltersRoute(
                account = key.storageKey,
                onBack = {},
                onAdd = {},
                onEdit = {},
                viewModelFactory = factory,
                handle = "@lain@wired.example",
            )
        }
    }

    /** Shows the route under [owner]'s lifecycle, for as long as [isShown], keeping its saved state. */
    private fun show(owner: TestOwner = TestOwner()) {
        session.filters.filters = { Outcome.Success(listOf(spoilers, politics)) }
        session.filters.delete = { Outcome.Success(Unit) }
        compose.setContent {
            val holder = rememberSaveableStateHolder()
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                if (isShown) holder.SaveableStateProvider("filters") { Route() }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("spoilers"), timeoutMillis = WAIT_MILLIS)
    }

    private fun waitForSecondLoad() {
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.filters.calls.size > 1 }
        assertEquals(listOf("filters", "filters"), session.filters.calls)
    }

    @Test
    fun `loads once and shows the filters under the handle`() {
        show()
        compose.onNodeWithText("politics").assertExists()
        compose.onNodeWithText("@lain@wired.example").assertExists()
        compose.waitForIdle()
        assertEquals(listOf("filters"), session.filters.calls)
    }

    @Test
    fun `deletes a filter once confirmed`() {
        show()
        compose.onAllNodesWithContentDescription("delete")[0].performClick()
        compose.onNode(hasContentDescription("delete") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "delete 12" in session.filters.calls }
        compose.waitForIdle()
        compose.onNodeWithText("spoilers").assertDoesNotExist()
    }

    @Test
    fun `loads again when resumed`() {
        val owner = TestOwner()
        show(owner)
        compose.runOnIdle { owner.registry.currentState = Lifecycle.State.CREATED }
        compose.runOnIdle { owner.registry.currentState = Lifecycle.State.RESUMED }
        waitForSecondLoad()
    }

    @Test
    fun `loads again when it comes back into the composition`() {
        show()
        // Each change is made on the UI thread and checked, so the screen has really left before it returns.
        compose.runOnIdle { isShown = false }
        compose.onNodeWithText("spoilers").assertDoesNotExist()
        compose.runOnIdle { isShown = true }
        compose.onNodeWithText("spoilers").assertExists()
        waitForSecondLoad()
    }

    /** A resumed lifecycle a test can move. */
    private class TestOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)

        override val lifecycle: Lifecycle
            get() = registry

        init {
            registry.currentState = Lifecycle.State.RESUMED
        }
    }
}

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
