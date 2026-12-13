package zone.thewired.droid.feature.admin.announcements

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
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the announcements list wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AnnouncementsRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** What the editor was asked to open, in order. */
    private val edited = mutableListOf<String?>()

    /** Shows the route over a server with one announcement, and waits for it to arrive. */
    private fun show() {
        session.admin.announcements.announcements = {
            Outcome.Success(Page(listOf(AdminSamples.announcement("1")), next = null, previous = null))
        }
        session.admin.announcements.delete = { Outcome.Success(Unit) }
        val viewModel =
            AnnouncementsViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                AnnouncementsRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    onEdit = { edited += it },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Maintenance tonight"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `lists the server's announcements and deletes one`() {
        show()
        compose.onNodeWithText("[delete]").performClick()
        compose.onNode(hasText("[delete]") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "delete 1" in session.admin.announcements.calls }
    }

    @Test
    fun `new opens the editor`() {
        show()
        compose.onNodeWithText("[new announcement]").performClick()
        assertEquals(listOf<String?>(null), edited)
    }
}
