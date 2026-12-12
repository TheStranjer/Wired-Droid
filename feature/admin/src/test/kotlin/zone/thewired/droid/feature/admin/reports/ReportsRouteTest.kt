package zone.thewired.droid.feature.admin.reports

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the reports list wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportsRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val report = SampleData.adminReport("1")
    private val handle =
        report.target.author.handle
            .toString()
    private val opened = mutableListOf<String>()

    /** Shows the route over a server with one open report, and waits for it to arrive. */
    private fun show() {
        session.admin.reports.reports = { state, _ ->
            val reports = if (state == AdminReportState.Open) listOf(report) else emptyList()
            Outcome.Success(Page(reports, next = null, previous = null))
        }
        val viewModel =
            ReportsViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                ReportsRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    onOpenReport = { opened += it },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(handle), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the server's open reports and opens one`() {
        show()
        compose.onNodeWithText(handle).performClick()
        assertEquals(listOf("1"), opened)
    }

    @Test
    fun `switching the filter asks for those reports`() {
        show()
        compose.onNodeWithText("[closed]").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "reports Closed null" in session.admin.reports.calls }
    }
}
