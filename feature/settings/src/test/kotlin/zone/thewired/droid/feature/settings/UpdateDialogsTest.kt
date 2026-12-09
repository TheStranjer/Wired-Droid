package zone.thewired.droid.feature.settings

import androidx.activity.ComponentDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.update.InstallFailure
import zone.thewired.droid.core.update.LatestRelease
import zone.thewired.droid.core.update.ReleaseVersion
import zone.thewired.droid.core.update.UpdateStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** What the update dialogs draw and report. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class UpdateDialogsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val release =
        LatestRelease(
            version = ReleaseVersion(name = "1.1.0", code = 1_001_000),
            notes = "polls close on time\nthe timeline scrolls smoothly",
            apkName = "wired-droid-1.1.0.apk",
            apkUrl = "https://example.invalid/wired-droid-1.1.0.apk",
            apkSize = 200,
            sha256 = "a".repeat(64),
        )

    private val reports = mutableListOf<String>()

    private fun showOffer(offered: LatestRelease = release) {
        compose.setContent {
            WiredTheme {
                UpdateOfferDialog(
                    release = offered,
                    onUpdate = { reports += "update" },
                    onLater = { reports += "later" },
                    onSkip = { reports += "skip" },
                )
            }
        }
    }

    private fun showProgress(status: () -> UpdateStatus) {
        compose.setContent {
            WiredTheme {
                UpdateProgressDialog(status = status(), onHide = { reports += "hide" })
            }
        }
    }

    private fun showFailure() {
        compose.setContent {
            WiredTheme {
                UpdateFailedDialog(
                    status = UpdateStatus.InstallFailed(release = release, reason = InstallFailure.Storage),
                    onClose = { reports += "close" },
                )
            }
        }
    }

    private fun assertText(text: String) {
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun click(label: String) {
        compose.onNodeWithText(label).performClick()
    }

    private fun goBack() {
        compose.runOnUiThread {
            assertIs<ComponentDialog>(ShadowDialog.getLatestDialog()).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()
    }

    @Test
    fun `the offer names the version and shows its notes`() {
        showOffer()
        assertText("> version 1.1.0 is out")
        assertText(release.notes)
    }

    @Test
    fun `the offer says so when there are no notes`() {
        showOffer(release.copy(notes = " \n"))
        assertText("a new release of Wired Droid is ready to install")
    }

    @Test
    fun `each button of the offer reports its choice`() {
        showOffer()
        click("[update]")
        click("[skip this version]")
        click("[later]")
        assertEquals(listOf("update", "skip", "later"), reports)
    }

    @Test
    fun `dismissing the offer means later`() {
        showOffer()
        goBack()
        assertEquals(listOf("later"), reports)
    }

    @Test
    fun `the progress follows the download and the install`() {
        var status by mutableStateOf<UpdateStatus>(UpdateStatus.Downloading(release = release, bytesRead = 100))
        showProgress { status }
        assertText("> updating")
        assertText("downloading version 1.1.0: 50%")
        status = UpdateStatus.Installing(release)
        assertText("waiting for Android to install version 1.1.0")
    }

    @Test
    fun `the progress can be hidden by its button and by back`() {
        showProgress { UpdateStatus.Installing(release) }
        click("[hide]")
        goBack()
        assertEquals(listOf("hide", "hide"), reports)
    }

    @Test
    fun `the failure says why and can be closed`() {
        showFailure()
        assertText("> update failed")
        assertText("the update to version 1.1.0 failed: not enough room to save it")
        click("[close]")
        goBack()
        assertEquals(listOf("close", "close"), reports)
    }

    @Test
    fun `draws the offer`() {
        showOffer()
        compose.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `draws the progress`() {
        showProgress { UpdateStatus.Downloading(release = release, bytesRead = 100) }
        compose.onNode(isDialog()).captureRoboImage()
    }
}
