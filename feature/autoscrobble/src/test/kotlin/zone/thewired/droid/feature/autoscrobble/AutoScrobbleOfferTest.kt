package zone.thewired.droid.feature.autoscrobble

import androidx.activity.ComponentDialog
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The auto-scrobble offer wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h900dp")
class AutoScrobbleOfferTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** How often the offer asked for the settings. */
    private var opened = 0

    /** Shows the offer for one signed-in account, with the reader's choice at [optIn]. */
    private fun show(optIn: AutoScrobbleOptIn) {
        val viewModel =
            AutoScrobbleOfferViewModel(
                repository = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(AutoScrobbleSettings(optIn = optIn)),
                accounts =
                    AutoScrobbleTestDoubles.FakeAccountRepository(listOf(AutoScrobbleTestDoubles.account("1"))),
                log = compose.log,
            )
        compose.setContent {
            WiredTheme { AutoScrobbleOffer(onOpenSettings = { opened++ }, viewModel = viewModel) }
        }
    }

    @Test
    fun `asks while undecided and opens the settings on yes`() {
        show(AutoScrobbleOptIn.Undecided)
        compose.onNodeWithText("> auto-scrobble?").assertIsDisplayed()

        compose.onNodeWithText("[yes]").performClick()
        compose.waitUntil { opened > 0 }
        compose.waitForIdle()

        assertEquals(1, opened)
        compose.onNodeWithText("> auto-scrobble?").assertDoesNotExist()
    }

    @Test
    fun `back closes the question`() {
        show(AutoScrobbleOptIn.Undecided)
        compose.onNodeWithText("> auto-scrobble?").assertIsDisplayed()

        compose.runOnUiThread {
            assertIs<ComponentDialog>(ShadowDialog.getLatestDialog()).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()

        compose.onNodeWithText("> auto-scrobble?").assertDoesNotExist()
    }

    @Test
    fun `does not ask once on`() {
        show(AutoScrobbleOptIn.On)

        compose.onNodeWithText("> auto-scrobble?").assertDoesNotExist()
    }
}
