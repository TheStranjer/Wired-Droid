package zone.thewired.droid.core.ui.time

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RememberNowTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var seconds = 100L

    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochSeconds(seconds)
        }

    /** Lets a bit more than [duration] of the test's own time pass, enough for the tick that is due to fire. */
    private fun passTime(duration: Duration) {
        compose.mainClock.advanceTimeBy(duration.inWholeMilliseconds + 1.seconds.inWholeMilliseconds)
    }

    @Test
    fun `reads the clock again after every tick`() {
        compose.mainClock.autoAdvance = false
        compose.setContent { Text("now ${rememberNow(clock = clock, tick = 30.seconds).epochSeconds}") }
        compose.onNodeWithText("now 100").assertIsDisplayed()
        seconds = 130L
        passTime(30.seconds)
        compose.onNodeWithText("now 130").assertIsDisplayed()
        seconds = 160L
        passTime(30.seconds)
        compose.onNodeWithText("now 160").assertIsDisplayed()
    }

    @Test
    fun `starts again when the tick changes`() {
        compose.mainClock.autoAdvance = false
        val tick = mutableStateOf(30.seconds)
        compose.setContent { Text("now ${rememberNow(clock = clock, tick = tick.value).epochSeconds}") }
        tick.value = 1.minutes
        seconds = 200L
        passTime(1.minutes)
        compose.onNodeWithText("now 200").assertIsDisplayed()
    }
}
