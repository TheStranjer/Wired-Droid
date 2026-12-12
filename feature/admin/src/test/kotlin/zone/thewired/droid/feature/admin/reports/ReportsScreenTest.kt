package zone.thewired.droid.feature.admin.reports

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the reports list shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportsScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    private val report = SampleData.adminReport("1")
    private val handle = "${report.target.author.handle}"
    private val opened = mutableListOf<String>()
    private val selected = mutableListOf<AdminReportState?>()
    private var backs = 0

    private val actions =
        ReportsActions(
            onBack = { backs++ },
            onSelectFilter = { selected += it },
            onOpen = { opened += it },
        )

    /** Shows the list of [shown], filtered to open reports. */
    private fun show(shown: List<AdminReport> = listOf(report)) {
        val data = ReportsFixtures.loaded(shown)
        compose.setContent {
            val reports = data.collectAsLazyPagingItems()
            WiredTheme {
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
    fun `lists reports with who filed them and how many posts`() {
        show()
        compose.onNodeWithText("> reports").assertIsDisplayed()
        compose.onNodeWithText(handle).assertIsDisplayed()
        compose.onNodeWithText("reported by ${report.reporter.author.handle}").assertIsDisplayed()
        compose.onNodeWithText("spam").assertIsDisplayed()
        compose.onNodeWithText("1 post").assertIsDisplayed()
        // The filter button and the row's tag.
        compose.onAllNodesWithText("[open]").assertCountEquals(2)
        compose.onNodeWithText("no reports here. quiet day.").assertDoesNotExist()
    }

    @Test
    fun `tags each row with its state`() {
        show(
            listOf(
                report.copy(state = AdminReportState.Resolved),
                SampleData.adminReport("2").copy(state = AdminReportState.Closed),
            ),
        )
        compose.onAllNodesWithText("[resolved]").assertCountEquals(2)
        compose.onAllNodesWithText("[closed]").assertCountEquals(2)
    }

    @Test
    fun `tapping a report opens it`() {
        show()
        compose.onNodeWithText(handle).performClick()
        assertEquals(listOf("1"), opened)
    }

    @Test
    fun `the filter buttons pick a state`() {
        show(shown = emptyList())
        listOf("[open]", "[resolved]", "[closed]", "[all]").forEach { compose.onNodeWithText(it).performClick() }
        assertEquals(
            listOf(AdminReportState.Open, AdminReportState.Resolved, AdminReportState.Closed, null),
            selected,
        )
    }

    @Test
    fun `an empty list says so`() {
        show(shown = emptyList())
        compose.onNodeWithText("no reports here. quiet day.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }
}
