package zone.thewired.droid.feature.admin.users

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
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
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the users list wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UsersRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val user = SampleData.adminUser("2")
    private val handle =
        user.author.handle
            .toString()
    private val opened = mutableListOf<String>()

    /** Shows the route over a server with one account, and waits for it to arrive. */
    private fun show() {
        session.admin.users.users = { _, _ -> Outcome.Success(Page(listOf(user), next = null, previous = null)) }
        val viewModel =
            UsersViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                UsersRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    onOpenUser = { opened += it },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(handle), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the server's accounts and opens one`() {
        show()
        compose.onNodeWithText(handle).performClick()
        assertEquals(listOf("2"), opened)
    }

    @Test
    fun `searching asks for the typed text`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("ann")
        compose.onNodeWithText("[search]").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "users ann|Any|Any|Any null" in session.admin.users.calls }
    }
}
