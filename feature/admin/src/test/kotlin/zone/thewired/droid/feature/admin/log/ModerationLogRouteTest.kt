package zone.thewired.droid.feature.admin.log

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
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the moderation log wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModerationLogRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The account under test. */
    private val key = SampleData.accountKey()

    /** The session of the account. */
    private val session = FakeAccountSession(key)

    @Test
    fun `searches the server's log`() {
        val entry = AdminSamples.logEntry("1")
        session.admin.moderationLog.entries = { _, _ ->
            Outcome.Success(Page(listOf(entry), next = null, previous = null))
        }
        val viewModel =
            ModerationLogViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                ModerationLogRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(entry.message), timeoutMillis = WAIT_MILLIS)
        compose.onNode(hasSetTextAction()).performTextInput("spam")
        compose.onNodeWithText("[search]").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            "entries spam null" in session.admin.moderationLog.calls
        }
    }
}
