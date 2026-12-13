package zone.thewired.droid.feature.admin.announcements

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the announcement editor wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AnnouncementEditorRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** How many times the editor has closed. */
    private var done = 0

    /** Shows the route editing [announcementId], or writing a new announcement. */
    private fun show(announcementId: String? = null) {
        session.admin.announcements.announcement = { Outcome.Success(AdminSamples.announcement(it)) }
        session.admin.announcements.create = { Outcome.Success(AdminSamples.announcement("2")) }
        val viewModel =
            AnnouncementEditorViewModel(
                account = key.storageKey,
                announcementId = announcementId,
                sessions = SessionProvider { session },
                zone = ZoneId.of("UTC"),
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                AnnouncementEditorRoute(
                    account = key.storageKey,
                    announcementId = announcementId,
                    handle = "@lain@wired.example",
                    onDone = { done++ },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
    }

    @Test
    fun `saving a new announcement closes the editor`() {
        show()
        compose.onNodeWithText("what everyone should know").performTextInput("Hello")
        compose.onNodeWithText("[save]").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { done > 0 }
        compose.waitForIdle()
        assertEquals(1, done)
        assertTrue("create Hello" in session.admin.announcements.calls)
    }

    @Test
    fun `editing shows the loaded announcement`() {
        show(announcementId = "1")
        compose.waitUntilAtLeastOneExists(hasText("Maintenance tonight"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("> edit announcement").assertExists()
    }
}
