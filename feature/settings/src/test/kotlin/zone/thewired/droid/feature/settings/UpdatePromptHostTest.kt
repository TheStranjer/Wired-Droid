package zone.thewired.droid.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.update.UpdateStatus
import zone.thewired.droid.feature.settings.SettingsTestDoubles.FakeSettingsRepository
import zone.thewired.droid.feature.settings.SettingsTestDoubles.releaseRoutes
import zone.thewired.droid.feature.settings.SettingsTestDoubles.updateCoordinator
import java.security.MessageDigest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val OFFER = "> version 1.1.0 is out"
private const val PROGRESS = "> updating"
private const val FAILURE = "> update failed"

/** How long the updater's requests get to answer; the first one also loads the HTTP client's classes. */
private const val TIMEOUT_MILLIS = 10_000L

/** When the update pop-ups show over the app. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class UpdatePromptHostTest {
    @get:Rule
    val compose = WiredComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val repository = FakeSettingsRepository()
    private val updaterScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        updaterScope.cancel()
    }

    /**
     * Hosts the prompt over an updater that answers from [routes] and downloads on [downloads], and waits for
     * the offer to show.
     */
    private fun show(
        routes: Map<String, String> = releaseRoutes,
        downloads: CoroutineDispatcher = Dispatchers.IO,
    ): UpdatePromptViewModel {
        val viewModel =
            UpdatePromptViewModel(
                updateCoordinator(
                    settings = repository,
                    scope = updaterScope,
                    log = compose.log,
                    directory = folder.root,
                    routes = routes,
                    downloads = downloads,
                ),
            )
        compose.setContent {
            WiredTheme {
                UpdatePromptHost(viewModel = viewModel)
            }
        }
        awaitText(OFFER)
        return viewModel
    }

    private fun awaitText(text: String) {
        compose.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun click(label: String) {
        compose.onNodeWithText(label).performClick()
        compose.waitForIdle()
    }

    private fun assertText(text: String) {
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun assertNoText(text: String) {
        compose.onNodeWithText(text).assertDoesNotExist()
    }

    @Test
    fun `offers the release that is out until later`() {
        val _ = show()
        assertText(OFFER)

        click("[later]")

        assertNoText(OFFER)
    }

    @Test
    fun `skipping remembers the version`() {
        val _ = show()

        click("[skip this version]")

        assertNoText(OFFER)
        assertEquals(1_001_000, repository.current.value.skippedUpdateCode)
    }

    @Test
    fun `hidden progress stays hidden while Android installs`() {
        val downloads = StandardTestDispatcher()
        val apk = "wired-apk"
        val hash = MessageDigest.getInstance("SHA-256").digest(apk.encodeToByteArray()).toHexString()
        val routes =
            releaseRoutes +
                mapOf(
                    "https://example.invalid/SHA256SUMS" to "$hash  app.apk",
                    "https://example.invalid/app.apk" to apk,
                )
        val viewModel = show(routes = routes, downloads = downloads)
        click("[update]")
        assertNoText(OFFER)
        assertText(PROGRESS)
        assertText("downloading version 1.1.0: 0%")

        click("[hide]")
        assertNoText(PROGRESS)

        compose.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            downloads.scheduler.runCurrent()
            viewModel.status.value is UpdateStatus.Installing
        }
        compose.waitForIdle()
        assertNoText(PROGRESS)
    }

    @Test
    fun `says why the install failed until it is closed`() {
        val _ = show()
        click("[update]")
        awaitText(FAILURE)
        assertText("the update to version 1.1.0 failed: GitHub refused the download")

        click("[close]")

        assertNoText(FAILURE)
    }
}
