package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** The notification permission, spelled out because the constant needs API 33. */
private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

/** The settings screen wired to its view model and the system's pages. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AutoScrobbleSettingsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val repository = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(AutoScrobbleSettings())
    private val recovery =
        AutoScrobbleTestDoubles.FakeListenerRecovery().apply { next = ListenerStatus.NotGranted }

    private val checks = AutoScrobbleTestDoubles.FakeStayRunningChecks()
    private val keeper = AutoScrobbleTestDoubles.FakeKeepListening(repository)

    /** A view model on fakes, for one signed-in account. */
    private fun viewModel(): AutoScrobbleSettingsViewModel =
        AutoScrobbleSettingsViewModel(
            repository = repository,
            accounts = AutoScrobbleTestDoubles.FakeAccountRepository(listOf(AutoScrobbleTestDoubles.account("1"))),
            recovery = recovery,
            log = compose.log,
            labels = { it },
            checks = checks,
            keeper = keeper,
        )

    private fun show(viewModel: AutoScrobbleSettingsViewModel = viewModel()) {
        compose.setContent {
            WiredTheme { AutoScrobbleSettingsRoute(viewModel = viewModel) }
        }
    }

    /** Taps what reads [text], scrolling to it first. */
    private fun tap(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun `stores an app's next mode`() {
        repository.settings.value = AutoScrobbleSettings(seenPlayers = setOf("com.spotify.music"))
        show()

        tap("[always]")

        compose.waitUntil { repository.settings.value.playerModes["com.spotify.music"] == PlayerMode.Ask }
    }

    @Test
    fun `re-checks the listener when resumed`() {
        val viewModel = viewModel()
        // Granted after the view model was made, as when the reader comes back from system settings.
        recovery.next = ListenerStatus.Running

        show(viewModel)

        compose
            .onNodeWithText("notification access is on and the listener is running")
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals(1, recovery.rechecks)
    }

    @Test
    fun `re-checks the listener on the button`() {
        show()
        compose.waitForIdle()
        val before = recovery.rechecks

        tap("[re-check now]")

        assertEquals(before + 1, recovery.rechecks)
    }

    @Test
    fun `opens the notification access settings`() {
        show()

        tap("[open notification access]")

        val started = assertNotNull(shadowOf(application).nextStartedActivity)
        assertEquals(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, started.action)
    }

    @Test
    fun `opens the app's info page`() {
        show()

        tap("[open app info]")

        val started = assertNotNull(shadowOf(application).nextStartedActivity)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started.action)
        assertEquals("package:${application.packageName}", started.dataString)
    }

    @Test
    fun `opens the battery optimization settings`() {
        show()

        tap("[battery optimization settings]")

        val started = assertNotNull(shadowOf(application).nextStartedActivity)
        assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, started.action)
    }

    @Test
    fun `opens MIUI's autostart page`() {
        checks.hasPage = true
        show()

        tap("[autostart settings]")

        val started = assertNotNull(shadowOf(application).nextStartedActivity)
        assertEquals(autostartIntent().component, started.component)
    }

    @Test
    fun `opens app info where the autostart page is missing`() =
        assertAutostartFallback(ActivityNotFoundException("no such page"))

    @Test
    fun `opens app info where the autostart page is closed to the app`() =
        assertAutostartFallback(SecurityException("not exported"))

    /** Checks that app info opens when starting the autostart page throws [refusal]. */
    private fun assertAutostartFallback(refusal: RuntimeException) {
        val refusing =
            object : ContextWrapper(application) {
                override fun startActivity(intent: Intent) {
                    if (intent.component != null) throw refusal
                    super.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }

        openAutostart(refusing)

        val started = assertNotNull(shadowOf(application).nextStartedActivity)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started.action)
        assertEquals("package:${application.packageName}", started.dataString)
    }

    @Test
    fun `turns on with the notification permission`() {
        shadowOf(application).grantPermissions(POST_NOTIFICATIONS)
        show()

        tap("auto-scrobble")

        compose.waitUntil { repository.settings.value.optIn == AutoScrobbleOptIn.On }
        compose.onNodeWithText("auto-scrobble").assertIsOn()
    }

    @Test
    fun `turns on even without the notification permission`() {
        shadowOf(application).denyPermissions(POST_NOTIFICATIONS)
        show()

        tap("auto-scrobble")

        compose.waitUntil { repository.settings.value.optIn == AutoScrobbleOptIn.On }
    }

    @Test
    fun `stores keep listening`() {
        show()

        tap("keep listening in the background")

        compose.waitUntil { keeper.syncs.any { it.isKeptListening } }
    }

    @Test
    fun `stores the other choices`() {
        show()

        tap("ask me which one counts")
        tap("unlisted")

        compose.waitUntil {
            repository.settings.value.isPriorityBypassed &&
                repository.settings.value.visibility == Visibility.Unlisted
        }
    }
}
