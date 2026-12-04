package zone.thewired.droid.feature.lists

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.lists.ListsFixtures.friends
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)

    private fun show() {
        session.lists.lists = { Outcome.Success(listOf(friends)) }
        session.lists.create = { title -> Outcome.Success(TimelineList("9", title)) }
        val viewModel =
            ListsViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                ListsRoute(
                    account = key.storageKey,
                    onBack = {},
                    onOpen = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                    handle = "@lain@wired.example",
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasContentDescription("friends"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `loads and shows the lists under the handle`() {
        show()
        compose.onNodeWithText("@lain@wired.example").assertExists()
    }

    @Test
    fun `creates a list from the typed title`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("pals")
        compose.onNodeWithContentDescription("create").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "create pals" in session.lists.calls }
        compose.waitUntilAtLeastOneExists(hasContentDescription("pals"), timeoutMillis = WAIT_MILLIS)
    }
}

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
