package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.AutoScrobbleTestDoubles.autoScrobbleOfferViewModelFactory
import zone.thewired.droid.ComposeTestDoubles.composeViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.TestDoubles.scrobbleViewModelFactory
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The running app keeps its navigation tracker up to date. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationTrackingTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val tracker = NavigationTracker()

    private val snapshot: NavigationSnapshot get() = tracker.snapshot.value

    private fun show(sharedLink: String? = null) {
        val timelineFactory = timelineViewModelFactory(onLoad = {})
        val composeFactory = composeViewModelFactory()
        val scrobbleFactory = scrobbleViewModelFactory()
        val offerFactory = autoScrobbleOfferViewModelFactory()
        val notificationsFactory = notificationsViewModelFactory()
        compose.setContent {
            WiredTheme {
                WiredDroidApp(
                    state = shellState(listOf(account("1"))),
                    onSwitchAccount = {},
                    onSignOut = {},
                    sharedLink = sharedLink,
                    navigationTracker = tracker,
                    timelineViewModelFactory = timelineFactory,
                    composeViewModelFactory = composeFactory,
                    scrobbleViewModelFactory = scrobbleFactory,
                    autoScrobbleOfferViewModelFactory = offerFactory,
                    notificationsViewModelFactory = notificationsFactory,
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `follows the selected tab`() {
        show()
        assertEquals(false, snapshot.isInTheMiddle())
        compose.onAllNodesWithText("notifs").onLast().performClick()
        compose.waitForIdle()
        assertEquals(Tab.Notifications, snapshot.selectedTab)
        assertEquals(true, snapshot.isInTheMiddle())
    }

    @Test
    fun `follows the back stack and what the composer holds`() {
        show()
        compose.onNodeWithContentDescription("post").performClick()
        compose.waitForIdle()
        assertEquals(2, snapshot.stacks.getValue(Tab.Home).size)
        assertEquals(false, snapshot.hasUnsentText)
        compose.onNode(hasSetTextAction()).performTextInput("Hello world")
        compose.waitForIdle()
        assertEquals(true, snapshot.hasUnsentText)
    }

    @Test
    fun `follows the account switcher and the sign-out question`() {
        show()
        compose.onNodeWithText(account("1").handle.toString()).performClick()
        compose.waitForIdle()
        assertEquals(true, snapshot.isDialogOpen)
        compose.onNodeWithText("sign out").performClick()
        compose.waitForIdle()
        assertEquals(true, snapshot.isDialogOpen)
        compose.onNodeWithContentDescription("cancel sign-out").performClick()
        compose.waitForIdle()
        assertEquals(false, snapshot.isDialogOpen)
        assertEquals(false, snapshot.isInTheMiddle())
    }

    @Test
    fun `follows the scrobble form`() {
        show(sharedLink = "https://youtu.be/dQw4w9WgXcQ")
        assertEquals(Scrobble::class, snapshot.stacks.getValue(Tab.Home).last()::class)
        assertEquals(false, snapshot.isSendInFlight)
        assertEquals(true, snapshot.isInTheMiddle())
    }
}
