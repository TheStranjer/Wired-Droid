package zone.thewired.droid.feature.admin.reports

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test

/** Draws the reports list. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportsScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    private var theme by mutableStateOf(ThemeName.Wired)

    private val actions = ReportsActions(onBack = {}, onSelectFilter = {}, onOpen = {})

    /** Shows the list of [shown] in the current theme. */
    private fun show(shown: List<AdminReport>) {
        val data = ReportsFixtures.loaded(shown)
        compose.setContent {
            val reports = data.collectAsLazyPagingItems()
            WiredTheme(theme) {
                ReportsScreen(
                    account = "@lain@wired.example",
                    filter = AdminReportState.Open,
                    reports = reports,
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `draws the reports in every theme`() {
        val resolved = SampleData.adminReport("2").copy(state = AdminReportState.Resolved, comment = "")
        show(listOf(SampleData.adminReport("1"), resolved))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Reports_${next.name}.png")
        }
    }

    @Test
    fun `draws the empty reports list`() {
        show(emptyList())
        compose.onRoot().captureRoboImage()
    }
}
