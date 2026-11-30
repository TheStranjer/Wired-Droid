package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RelativeTimeScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val now = Instant.parse("2026-11-29T12:00:00Z")

    private fun show(elapsed: Duration) {
        compose.setContent { WiredTheme { RelativeTime(then = now - elapsed, now = now) } }
    }

    @Test
    fun `draws every unit in every theme`() {
        val elapsed = listOf(1.seconds, 30.seconds, 5.minutes, 3.hours, 2.days, 20.days)
        compose.setContent {
            EveryTheme {
                Row {
                    elapsed.forEach { RelativeTime(then = now - it, now = now) }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows now`() {
        show(1.seconds)
        compose.onNodeWithText("now").assertIsDisplayed()
    }

    @Test
    fun `shows seconds`() {
        show(30.seconds)
        compose.onNodeWithText("30s").assertIsDisplayed()
    }

    @Test
    fun `shows minutes`() {
        show(5.minutes)
        compose.onNodeWithText("5m").assertIsDisplayed()
    }

    @Test
    fun `shows hours`() {
        show(3.hours)
        compose.onNodeWithText("3h").assertIsDisplayed()
    }

    @Test
    fun `shows days`() {
        show(2.days)
        compose.onNodeWithText("2d").assertIsDisplayed()
    }

    @Test
    fun `shows the ISO date after a week`() {
        show(20.days)
        compose.onNodeWithText("2026-11-09").assertIsDisplayed()
    }

    @Test
    fun `follows the clock its caller ticks`() {
        val then = now - 5.minutes
        var tick by mutableIntStateOf(0)
        var clock by mutableStateOf(now)
        compose.setContent {
            WiredTheme {
                Column {
                    Text(text = "tick $tick")
                    RelativeTime(then = then, now = clock, modifier = Modifier)
                }
            }
        }
        tick++
        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithText("5m").assertIsDisplayed()

        clock += 1.hours
        compose.onNodeWithText("1h").assertIsDisplayed()
    }
}
