package zone.thewired.droid

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
import kotlin.test.Test

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    private val hilt = HiltAndroidRule(this)
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(hilt).around(compose)

    @Test
    fun `opens on the sign in screen when there are no accounts`() {
        compose.waitUntilAtLeastOneExists(hasText("> sign in"), timeoutMillis = SIGN_IN_TIMEOUT_MILLIS)
        compose.onNodeWithText("> sign in").assertIsDisplayed()
        compose.onNodeWithText("not wired up yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        /** How long the real settings and account stores may take to answer before the sign in screen shows. */
        const val SIGN_IN_TIMEOUT_MILLIS = 10_000L
    }
}
