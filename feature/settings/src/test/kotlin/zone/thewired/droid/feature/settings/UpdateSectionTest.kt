package zone.thewired.droid.feature.settings

import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.update.InstallFailure
import zone.thewired.droid.core.update.LatestRelease
import zone.thewired.droid.core.update.LookupFailure
import zone.thewired.droid.core.update.ReleaseVersion
import zone.thewired.droid.core.update.UpdateBlocker
import zone.thewired.droid.core.update.UpdateStatus
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class UpdateSectionTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val release =
        LatestRelease(
            version = ReleaseVersion(name = "1.1.0", code = 1_001_000),
            notes = "",
            apkName = "wired-droid-1.1.0.apk",
            apkUrl = "https://example.invalid/wired-droid-1.1.0.apk",
            apkSize = 200,
            sha256 = "a".repeat(64),
        )

    private var status by mutableStateOf<UpdateStatus>(UpdateStatus.Idle)
    private val switchChoices = mutableListOf<Boolean>()
    private var checks = 0
    private var installs = 0

    private fun show(
        initial: UpdateStatus,
        settings: AppSettings = AppSettings(),
    ) {
        status = initial
        val actions =
            SettingsActions(
                onSelectTheme = {},
                onSetAvatars = {},
                onSetMedia = {},
                onSetPush = {},
                onSetListensShown = {},
                onSetListenMaxAge = { _, _ -> },
                onSetListenSourceShown = {},
                onSaveLogs = {},
                onShareLogs = {},
                onOpenAutoScrobble = {},
                onBack = {},
                onOpenAccounts = {},
                onSetUpdateCheck = { switchChoices += it },
                onCheckForUpdates = { checks++ },
                onInstallUpdate = { installs++ },
            )
        compose.setContent {
            WiredTheme {
                UpdateSection(
                    settings = settings,
                    status = status,
                    actions = actions,
                    modifier = Modifier.background(WiredTheme.colors.background),
                )
            }
        }
    }

    private fun assertText(text: String) {
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun assertNoText(text: String) {
        compose.onNodeWithText(text).assertDoesNotExist()
    }

    private fun assertOnlyExplains(explanation: String) {
        assertText("> updates")
        assertText(explanation)
        assertNoText(SWITCH)
        assertNoText(CHECK)
        assertNoText(INSTALL)
    }

    @Test
    fun `a copy a store installed only says so`() {
        show(UpdateStatus.Off(UpdateBlocker.StoreInstall))
        assertOnlyExplains("this copy gets its updates from the store that installed it")
    }

    @Test
    fun `a debug build only says so`() {
        show(UpdateStatus.Off(UpdateBlocker.OtherBuild))
        assertOnlyExplains("debug builds never update themselves")
    }

    @Test
    fun `before a check it offers one`() {
        show(UpdateStatus.Idle)
        assertText("> updates")
        assertText("not checked yet")
        assertNoText(INSTALL)
        compose.onNodeWithText(CHECK).performClick()
        assertEquals(1, checks)
    }

    @Test
    fun `shows the switch as stored and reports it`() {
        show(UpdateStatus.Idle)
        compose.onNodeWithText(SWITCH).assertIsOn().performClick()
        assertEquals(listOf(false), switchChoices)
    }

    @Test
    fun `shows the switch off`() {
        show(UpdateStatus.Idle, AppSettings(isUpdateCheckEnabled = false))
        compose.onNodeWithText(SWITCH).assertIsOff()
        assertText(CHECK)
    }

    @Test
    fun `offers no check while checking`() {
        show(UpdateStatus.Checking)
        assertText("checking…")
        assertNoText(CHECK)
        assertNoText(INSTALL)
    }

    @Test
    fun `says when there is nothing newer`() {
        show(UpdateStatus.UpToDate)
        assertText("you have the newest release")
        assertText(CHECK)
    }

    @Test
    fun `offers to install or check again when a release is out`() {
        show(UpdateStatus.Available(release))
        assertText("version 1.1.0 is out")
        compose.onNodeWithText(INSTALL).performClick()
        compose.onNodeWithText(CHECK).performClick()
        assertEquals(1, installs)
        assertEquals(1, checks)
    }

    @Test
    fun `says why a check failed`() {
        show(UpdateStatus.CheckFailed(LookupFailure.Network))
        assertText("couldn’t reach GitHub to check for updates")
        status = UpdateStatus.CheckFailed(LookupFailure.Refused)
        assertText("couldn’t reach GitHub to check for updates")
        status = UpdateStatus.CheckFailed(LookupFailure.Malformed)
        assertText("the latest release on GitHub couldn’t be read")
        assertText(CHECK)
    }

    @Test
    fun `shows how far the download is`() {
        show(UpdateStatus.Downloading(release = release, bytesRead = 100))
        assertText("downloading version 1.1.0: 50%")
        assertNoText(CHECK)
        assertNoText(INSTALL)
        status = UpdateStatus.Downloading(release = release, bytesRead = 500)
        assertText("downloading version 1.1.0: 100%")
        status = UpdateStatus.Downloading(release = release.copy(apkSize = 0), bytesRead = 100)
        assertText("downloading version 1.1.0: 0%")
    }

    @Test
    fun `offers nothing while Android installs`() {
        show(UpdateStatus.Installing(release))
        assertText("waiting for Android to install version 1.1.0")
        assertNoText(CHECK)
        assertNoText(INSTALL)
    }

    @Test
    fun `says why the install failed`() {
        val reasons =
            mapOf(
                InstallFailure.Network to "no connection",
                InstallFailure.Refused to "GitHub refused the download",
                InstallFailure.ChecksumMismatch to "the download was damaged",
                InstallFailure.Storage to "not enough room to save it",
                InstallFailure.Rejected to "Android refused to install it",
            )
        assertEquals(InstallFailure.entries.toSet(), reasons.keys)
        show(UpdateStatus.Idle)
        reasons.forEach { (reason, text) ->
            status = UpdateStatus.InstallFailed(release = release, reason = reason)
            assertText("the update to version 1.1.0 failed: $text")
            assertText(CHECK)
            assertNoText(INSTALL)
        }
    }

    @Test
    fun `draws an available release`() {
        show(UpdateStatus.Available(release))
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        const val SWITCH = "check for updates every day"
        const val CHECK = "[check now]"
        const val INSTALL = "[download and install]"
    }
}
