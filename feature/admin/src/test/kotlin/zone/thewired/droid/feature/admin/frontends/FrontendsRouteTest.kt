package zone.thewired.droid.feature.admin.frontends

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the frontends screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FrontendsRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    @Test
    fun `lists the server's frontends and installs one`() {
        session.admin.frontends.frontends = { Outcome.Success(listOf(FrontendsFixtures.adminFe)) }
        session.admin.frontends.install = { _, _ ->
            Outcome.Success(listOf(AdminSamples.frontend(name = "admin-fe")))
        }
        val viewModel =
            FrontendsViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                FrontendsRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("admin-fe"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("[install]").performClick()
        compose.onNode(hasText("[install]") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntilAtLeastOneExists(hasText("admin-fe is installed."), timeoutMillis = WAIT_MILLIS)
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "install admin-fe stable" in session.admin.frontends.calls }
    }
}
