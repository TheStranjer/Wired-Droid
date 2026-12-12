package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportNote
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.time.Instant

/** Draws the report screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp")
class ReportScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme the screen is drawn in; changing it redraws. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** An open, assignable report with one note. */
    private val noted =
        SampleData.adminReport("1").copy(
            notes =
                listOf(
                    AdminReportNote(
                        id = "n1",
                        content = "looked at the posts",
                        createdAt = Instant.fromEpochSeconds(1_700_000_000),
                        authorNickname = "mod",
                    ),
                ),
        )

    /** Shows the screen holding [report] in the current theme. */
    private fun show(report: AdminReport) {
        val state = ReportUiState(report = report, isLoading = false)
        val draft = TextFieldState()
        val actions =
            ReportActions(
                onBack = {},
                onRetry = {},
                onSetState = {},
                onAssignToSelf = {},
                onUnassign = {},
                onAddNote = {},
                onDeleteNote = {},
                onDismissError = {},
            )
        compose.setContent {
            WiredTheme(theme) {
                ReportScreen(
                    state = state,
                    noteDraft = draft,
                    account = "@lain@wired.example",
                    now = Instant.fromEpochSeconds(1_800_000_000),
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `draws an open report in every theme`() {
        show(noted)
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Report_${next.name}.png")
        }
    }

    @Test
    fun `draws a resolved report without note support`() {
        show(SampleData.adminReport("1").copy(state = AdminReportState.Resolved, hasNoteSupport = false))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Report_resolved.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the question before a note is deleted`() {
        show(noted)
        compose.onNodeWithText("[delete note]").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/Report_delete_note.png")
    }
}
