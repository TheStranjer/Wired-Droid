package zone.thewired.droid.feature.settings

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeAccountRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakePushSwitch
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeSettingsRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.account
import zone.thewired.droid.feature.settings.SettingsTestDoubles.device
import zone.thewired.droid.feature.settings.SettingsTestDoubles.releaseRoutes
import zone.thewired.droid.feature.settings.SettingsTestDoubles.updateCoordinator
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class SettingsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val repository = FakeSettingsRepository()
    private val logBuffer = LogBuffer(capacity = 10, clock = Clock.System)
    private val push = FakePushSwitch()

    // Unconfined: waiting on the Compose rule never runs what is only posted to the main looper.
    private val updaterScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())

    /** Made on first use, once [folder] exists. */
    private val viewModel by lazy {
        SettingsViewModel(
            repository = repository,
            logBuffer = logBuffer,
            accounts = FakeAccountRepository(listOf(account("1", setOf(Capability.Polls)))),
            deviceInfo = device,
            push = push,
            clock = SettingsViewModelTest.FixedClock,
            updates =
                updateCoordinator(
                    settings = repository,
                    scope = updaterScope,
                    log = compose.log,
                    directory = folder.root,
                    routes = releaseRoutes,
                ),
        )
    }
    private val started = mutableListOf<Intent>()
    private var autoScrobbleOpens = 0
    private var accountsOpens = 0

    private fun show(
        onOpenFilters: (() -> Unit)? = null,
        picker: ActivityResultRegistryOwner? = null,
        onOpenAdmin: (() -> Unit)? = null,
        capabilities: Capabilities = Capabilities.NONE,
        onOpenConnected: (() -> Unit)? = null,
    ) {
        compose.setContent {
            val base = LocalContext.current
            val recording = remember { RecordingContext(base, started) }
            val results = picker ?: checkNotNull(LocalActivityResultRegistryOwner.current)
            CompositionLocalProvider(
                LocalContext provides recording,
                LocalActivityResultRegistryOwner provides results,
                LocalAccountCapabilities provides capabilities,
            ) {
                WiredTheme {
                    SettingsRoute(
                        viewModel = viewModel,
                        onOpenAutoScrobble = { autoScrobbleOpens++ },
                        onOpenAccounts = { accountsOpens++ },
                        onBack = {},
                        onOpenFilters = onOpenFilters,
                        onOpenAdmin = onOpenAdmin,
                        onOpenConnectedTimeline = onOpenConnected,
                    )
                }
            }
        }
    }

    @Test
    fun `opens the content filters`() {
        var opened = 0
        show(onOpenFilters = { opened++ })
        compose.onNodeWithContentDescription("content filters").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
    }

    @Test
    fun `passes the connected timeline button through`() {
        var opened = 0
        show(onOpenConnected = { opened++ })
        compose.onNodeWithContentDescription("connected timeline").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
    }

    @Test
    fun `the admin button opens the admin panel`() {
        var opened = 0
        show(onOpenAdmin = { opened++ }, capabilities = Capabilities(setOf(Capability.AdminReports)))
        compose.onNodeWithText("[server admin]").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
    }

    @Test
    fun `shows the stored settings`() {
        repository.current.value = AppSettings(themeId = "bnet", areAvatarsShown = false)
        show()
        compose.onNodeWithText("> bnet").assertIsSelected()
        compose.onNodeWithText("show avatars").assertIsOff()
    }

    @Test
    fun `saves the theme that was tapped`() {
        show()
        compose.onNodeWithText("> lain").performClick()
        compose.waitUntil { repository.current.value.themeId == "lain" }
        compose.onNodeWithText("> lain").assertIsSelected()
    }

    @Test
    fun `saves the switches that were toggled`() {
        show()
        compose.onNodeWithText("show avatars").performClick()
        compose.onNodeWithText("show media previews").performClick()
        compose.waitUntil { !repository.current.value.areAvatarsShown && !repository.current.value.isMediaShown }
    }

    @Test
    fun `saves the listen display`() {
        show()
        compose.onNodeWithText("show listens on posts").performScrollTo().performClick()
        compose.waitUntil { !repository.current.value.areListensShown }
        compose.onNodeWithText("show listens on posts").performScrollTo().performClick()
        compose.waitUntil { repository.current.value.areListensShown }
        compose.onNodeWithText("show which app a listen was played in").performScrollTo().performClick()
        compose.waitUntil { !repository.current.value.isListenSourceShown }
        compose.onNodeWithContentDescription("more").performScrollTo().performClick()
        compose.waitUntil { repository.current.value.listenMaxAgeAmount == 3 }
    }

    @AfterTest
    fun tearDown() {
        updaterScope.cancel()
    }

    @Test
    fun `switches the update check, checks and installs through the view model`() {
        show()
        compose.onNodeWithText("check for updates every day").performScrollTo().performClick()
        compose.waitUntil { !repository.current.value.isUpdateCheckEnabled }
        compose.onNodeWithText("[check now]").performScrollTo().performClick()
        waitForText("version 1.1.0 is out")
        compose.onNodeWithText("[download and install]").performScrollTo().performClick()
        waitForText("the update to version 1.1.0 failed: GitHub refused the download")
    }

    /** Waits for a node with [text], giving the updater's own threads time to answer. */
    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = UPDATE_TIMEOUT_MILLIS) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `toggles push through the view model`() {
        grantNotificationPermission()
        show()
        compose.onNodeWithText("push notifications").performScrollTo().performClick()
        compose.waitUntil { push.calls == listOf("enable") }
        compose.onNodeWithText("push is on for every account").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `with the permission granted, the push switch turns push on`() {
        grantNotificationPermission()
        show()
        compose.onNodeWithText("push notifications").performScrollTo().performClick()
        compose.waitUntil { push.calls == listOf("enable") }
    }

    @Test
    fun `without the permission, the push switch asks for it and leaves push off`() {
        show()
        compose.onNodeWithText("push notifications").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(emptyList(), push.calls)
    }

    /** Grants the notification permission to the application under test. */
    private fun grantNotificationPermission() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(application).grantPermissions(NOTIFICATION_PERMISSION)
    }

    @Test
    fun `asks to open the auto-scrobble settings`() {
        show()
        compose.onNodeWithText("[auto-scrobble]").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, autoScrobbleOpens)
    }

    @Test
    fun `the accounts button goes where the route says`() {
        show()
        compose.onNodeWithText("[manage accounts]").performClick()
        compose.waitForIdle()
        assertEquals(1, accountsOpens)
    }

    @Test
    fun `opens the share sheet with the diagnostics as a file`() {
        logBuffer.log(LogLevel.Info, "net", "refresh with access_token=secret")
        show()
        compose.onNodeWithText("[share logs]").performScrollTo().performClick()
        compose.waitUntil { started.isNotEmpty() }
        val chooser = started.single()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = assertNotNull(chooser.wrappedIntent())
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        val uri = assertNotNull(send.streamExtra())
        val name = assertNotNull(uri.lastPathSegment)
        assertEquals("wired-droid-log-20231114-221320.txt", name)
        val application = ApplicationProvider.getApplicationContext<Application>()
        val text = File(application.cacheDir, "logs/$name").readText()
        assertEquals("Wired Droid 0.1.0 · Android 15 · Google Pixel 9", text.lines()[0])
        assertEquals("@user1@example.social · capabilities: Polls", text.lines()[1])
        assertFalse("secret" in text)
    }

    @Test
    fun `saves the diagnostics to the file the person picks`() {
        logBuffer.log(LogLevel.Info, "net", "hello")
        val application = ApplicationProvider.getApplicationContext<Application>()
        val file = File(application.cacheDir, "picked.txt")
        val picker = FakePicker(Uri.fromFile(file))
        show(picker = picker)
        compose
            .onNodeWithText("[save logs to a file]")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        compose.waitUntil { logBuffer.entries.any { it.message == "logs saved" } }
        assertEquals(listOf<Any?>("wired-droid-log-20231114-221320.txt"), picker.inputs)
        assertTrue("net: hello" in file.readText())
    }

    @Test
    fun `saves nothing when the person picks no file`() {
        val picker = FakePicker(picked = null)
        show(picker = picker)
        compose.onNodeWithText("[save logs to a file]").performScrollTo().performClick()
        compose.waitUntil { picker.inputs.isNotEmpty() }
        compose.waitForIdle()
        assertFalse(logBuffer.entries.any { it.message == "logs saved" })
    }

    private companion object {
        /** How long the updater may take to answer. */
        const val UPDATE_TIMEOUT_MILLIS = 5_000L
    }

    /** A file picker that records what it was asked and answers at once with [picked], or as dismissed. */
    internal class FakePicker(
        private val picked: Uri?,
    ) : ActivityResultRegistry(),
        ActivityResultRegistryOwner {
        /** What each launch was given, in order. */
        val inputs = mutableListOf<Any?>()
        override val activityResultRegistry: ActivityResultRegistry get() = this

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            inputs += input
            val code = if (picked == null) Activity.RESULT_CANCELED else Activity.RESULT_OK
            assertTrue(dispatchResult(requestCode, code, Intent().setData(picked)))
        }
    }

    /** A context that records the activities it is asked to start instead of starting them. */
    internal class RecordingContext(
        base: Context,
        private val intents: MutableList<Intent>,
    ) : ContextWrapper(base) {
        override fun startActivity(intent: Intent) {
            intents += intent
        }
    }
}

/** The intent a chooser offers, or null where the platform cannot say. */
internal fun Intent.wrappedIntent(): Intent? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    } else {
        null
    }

/** The stream a send intent attaches, or null where the platform cannot say. */
internal fun Intent.streamExtra(): Uri? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        null
    }
