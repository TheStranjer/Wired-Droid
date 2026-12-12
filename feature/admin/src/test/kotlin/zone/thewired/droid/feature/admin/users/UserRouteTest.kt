package zone.thewired.droid.feature.admin.users

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the account screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class UserRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The account as the server first answers it. */
    private val detail = SampleData.adminUserDetail("2")

    @Test
    fun `shows the account and acts on it`() {
        session.admin.users.user = { Outcome.Success(detail) }
        session.admin.users.perform = { _, _ ->
            Outcome.Success(detail.copy(user = detail.user.copy(isActive = false)))
        }
        val viewModel =
            UserViewModel(
                account = key.storageKey,
                userId = "2",
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                UserRoute(
                    account = key.storageKey,
                    userId = "2",
                    handle = "@lain@wired.example",
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        val handle =
            detail.user.author.handle
                .toString()
        compose.waitUntilAtLeastOneExists(hasText(handle), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("[make moderator]").performClick()
        compose.waitUntilAtLeastOneExists(hasText("[deactivated]"), timeoutMillis = WAIT_MILLIS)
        assertEquals(
            "perform 2 GrantModerator",
            session.admin.users.calls
                .last(),
        )
    }
}
