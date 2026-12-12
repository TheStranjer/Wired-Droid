package zone.thewired.droid.feature.admin.reports

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the report screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class ReportRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    /** The report as the server first answers it. */
    private val report = SampleData.adminReport("1")

    @Test
    fun `shows the report and resolves it`() {
        session.admin.reports.report = { Outcome.Success(report) }
        session.admin.reports.setState = { _, state -> Outcome.Success(report.copy(state = state)) }
        val viewModel =
            ReportViewModel(
                account = key.storageKey,
                reportId = "1",
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                ReportRoute(
                    account = key.storageKey,
                    reportId = "1",
                    handle = "@lain@wired.example",
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("spam"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("[resolve]").performClick()
        compose.waitUntilAtLeastOneExists(hasText("[reopen]"), timeoutMillis = WAIT_MILLIS)
        assertEquals(
            "setState 1 ${AdminReportState.Resolved.name}",
            session.admin.reports.calls
                .last(),
        )
    }
}
