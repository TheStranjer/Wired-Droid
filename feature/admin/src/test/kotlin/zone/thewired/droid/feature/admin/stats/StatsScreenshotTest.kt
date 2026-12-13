package zone.thewired.droid.feature.admin.stats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminStat
import kotlin.test.Test

/** Draws the stats screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class StatsScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Shows [stats] in the current theme. */
    private fun show(stats: List<AdminStat>) {
        val state = StatsUiState(stats = stats, isLoading = false)
        compose.setContent {
            WiredTheme(theme) {
                StatsScreen(account = "@lain@wired.example", state = state, onBack = {}, onRefresh = {})
            }
        }
    }

    @Test
    fun `draws the post counts in every theme`() {
        show(StatsFixtures.postCounts)
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Stats_Posts_${next.name}.png")
        }
    }

    @Test
    fun `draws the period's measures`() {
        show(StatsFixtures.measures)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Stats_Period.png")
    }

    @Test
    fun `draws the empty state`() {
        show(emptyList())
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Stats_Empty.png")
    }
}
