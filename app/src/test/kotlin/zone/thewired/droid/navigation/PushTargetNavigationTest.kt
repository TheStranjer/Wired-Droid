package zone.thewired.droid.navigation

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.AutoScrobbleTestDoubles.autoScrobbleOfferViewModelFactory
import zone.thewired.droid.ProfileTestDoubles.profileViewModelFactory
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TestDoubles.messagesViewModelFactory
import zone.thewired.droid.TestDoubles.notificationsViewModelFactory
import zone.thewired.droid.TestDoubles.scrobbleViewModelFactory
import zone.thewired.droid.TestDoubles.searchViewModelFactory
import zone.thewired.droid.TestDoubles.shellState
import zone.thewired.droid.TestDoubles.signInViewModelFactory
import zone.thewired.droid.TestDoubles.threadViewModelFactory
import zone.thewired.droid.TestDoubles.timelineViewModelFactory
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.push.PushTarget
import zone.thewired.droid.shell.ShellUiState
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks that a tapped push notification opens its screen as its account. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushTargetNavigationTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val first = account("1")
    private val second = account("2")
    private val switched = mutableListOf<AccountKey>()
    private var opened = 0

    /** Shows the app with the first of two accounts active and [pushTarget] waiting. */
    private fun show(
        pushTarget: PushTarget,
        state: ShellUiState = shellState(listOf(first, second)),
    ) {
        val timelineFactory = timelineViewModelFactory()
        val messagesFactory = messagesViewModelFactory()
        val searchFactory = searchViewModelFactory()
        val notificationsFactory = notificationsViewModelFactory()
        val profileFactory = profileViewModelFactory()
        val threadFactory = threadViewModelFactory()
        val scrobbleFactory = scrobbleViewModelFactory()
        val signInFactory = signInViewModelFactory()
        val offerFactory = autoScrobbleOfferViewModelFactory()
        compose.setContent {
            WiredTheme(state.themeName) {
                WiredDroidApp(
                    state = state,
                    onSwitchAccount = { switched += it },
                    onSignOut = {},
                    pushTarget = pushTarget,
                    onPushTargetOpen = { opened++ },
                    scrobbleViewModelFactory = scrobbleFactory,
                    autoScrobbleOfferViewModelFactory = offerFactory,
                    signInViewModelFactory = signInFactory,
                    timelineViewModelFactory = timelineFactory,
                    messagesViewModelFactory = messagesFactory,
                    searchViewModelFactory = searchFactory,
                    notificationsViewModelFactory = notificationsFactory,
                    profileViewModelFactory = profileFactory,
                    threadViewModelFactory = threadFactory,
                )
            }
        }
    }

    @Test
    fun `opens the post of a tapped notification as the active account`() {
        show(PushTarget(first.key.storageKey, "7", "9"))

        compose.onNodeWithText("> thread").assertIsDisplayed()
        assertEquals(1, opened)
        assertEquals(emptyList<AccountKey>(), switched)
    }

    @Test
    fun `opens the profile of a tapped follow`() {
        show(PushTarget(first.key.storageKey, null, "1"))

        compose.onNodeWithText("About me").assertIsDisplayed()
        assertEquals(1, opened)
    }

    @Test
    fun `switches to the account a tapped notification belongs to`() {
        show(PushTarget(second.key.storageKey, "7", "9"))

        compose.waitForIdle()
        assertEquals(listOf(second.key), switched)
        assertEquals(0, opened)
    }

    @Test
    fun `drops a tapped notification of an account that is gone`() {
        show(PushTarget("nobody", "7", "9"))

        compose.onNodeWithText("Hello timeline").assertIsDisplayed()
        assertEquals(1, opened)
        assertEquals(emptyList<AccountKey>(), switched)
    }
}
