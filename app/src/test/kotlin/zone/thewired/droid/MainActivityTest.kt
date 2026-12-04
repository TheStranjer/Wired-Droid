package zone.thewired.droid

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleOffer
import kotlin.test.Test
import kotlin.test.assertFalse

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    private val hilt = HiltAndroidRule(this)
    private val compose = WiredComposeRule.forActivity(MainActivity::class.java)

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(hilt).around(compose)

    @Test
    fun `opens on the sign in screen when there are no accounts`() {
        compose.waitUntilAtLeastOneExists(hasText("> connect to your server"), timeoutMillis = SIGN_IN_TIMEOUT_MILLIS)
        compose.onNodeWithText("> connect to your server").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    /** The scrobble form hands the offer a view model; only a Hilt activity can build the offer's own. */
    @Test
    fun `hilt gives the auto-scrobble offer its view model, which stays away without an account`() {
        compose.runOnUiThread { compose.activity.setContent { AutoScrobbleOffer(onOpenSettings = {}) } }
        compose.waitForIdle()

        compose.onNodeWithText("> connect to your server").assertDoesNotExist()
        compose.onNodeWithText("> auto-scrobble?").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "notnight")
    fun `keeps the status bar icons light when the system is in light mode`() {
        val window = compose.activity.window
        assertFalse(WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars)
    }

    private companion object {
        /** How long the real settings and account stores may take to answer before the sign in screen shows. */
        const val SIGN_IN_TIMEOUT_MILLIS = 10_000L
    }
}
