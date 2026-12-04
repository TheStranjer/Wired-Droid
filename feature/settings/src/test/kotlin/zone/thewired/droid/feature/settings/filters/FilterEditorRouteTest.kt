package zone.thewired.droid.feature.settings.filters

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
import zone.thewired.droid.feature.settings.filters.FilterFixtures.spoilers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FilterEditorRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.FilterGroups)))
    private var done = 0
    private val factory =
        viewModelFactory {
            initializer {
                FilterEditorViewModel(
                    account = key.storageKey,
                    filterId = null,
                    sessions = SessionProvider { session },
                    clock = Clock.System,
                    log = compose.log,
                )
            }
        }

    private fun show() {
        session.filters.create = { Outcome.Success(spoilers) }
        compose.setContent {
            WiredTheme {
                FilterEditorRoute(
                    account = key.storageKey,
                    filterId = null,
                    onDone = { done++ },
                    viewModelFactory = factory,
                )
            }
        }
    }

    private fun type(
        label: String,
        text: String,
    ) {
        compose.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextInput(text)
    }

    @Test
    fun `creates the typed filter and calls onDone once`() {
        show()
        type(label = "title", text = "spoilers")
        type(label = "word or phrase", text = "finale")
        compose.onNodeWithContentDescription("save").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { done > 0 }
        compose.waitForIdle()
        assertEquals(1, done)
        assertEquals(listOf("create spoilers"), session.filters.calls)
    }

    @Test
    fun `calls onDone when cancelled without saving`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, done)
        assertEquals(emptyList(), session.filters.calls)
    }
}

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
