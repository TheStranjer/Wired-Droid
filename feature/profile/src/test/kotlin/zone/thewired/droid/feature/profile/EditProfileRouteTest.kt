package zone.thewired.droid.feature.profile

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ProfileFieldEdit
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditProfileRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private var done = 0

    private fun show() {
        session.profiles.editableProfile =
            { Outcome.Success(EditableProfile("Lain", "Present day", listOf(ProfileFieldEdit("Site", "example.com")))) }
        session.profiles.updateProfile = { Outcome.Success(ProfileFixtures.profile()) }
        val viewModel =
            EditProfileViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                EditProfileRoute(
                    account = key.storageKey,
                    onDone = { done++ },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Lain"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `calls onDone once after saving`() {
        show()
        compose.onNodeWithContentDescription("save").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { done > 0 }
        compose.waitForIdle()
        assertEquals(1, done)
        assertEquals("updateProfile Lain", session.profiles.calls.last())
    }

    @Test
    fun `calls onDone when cancelled without saving`() {
        show()
        compose.onNodeWithContentDescription("cancel edit").performClick()
        assertEquals(1, done)
        assertEquals(listOf("editableProfile"), session.profiles.calls)
    }

    @Test
    fun `adds and removes a field`() {
        show()
        compose.onNodeWithContentDescription("add field").performClick()
        compose.waitUntilNodeCount(hasContentDescription("remove"), 2, timeoutMillis = WAIT_MILLIS)
        compose.onAllNodesWithContentDescription("remove")[0].performClick()
        compose.waitUntilNodeCount(hasContentDescription("remove"), 1, timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Site").assertDoesNotExist()
    }
}

/** How long a test lets the view model do its work on its own thread before it gives up. */
private const val WAIT_MILLIS = 10_000L
