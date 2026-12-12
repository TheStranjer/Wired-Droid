package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReportNote
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Tests what the report screen shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp")
class ReportScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The report on show unless a test says otherwise. */
    private val report = SampleData.adminReport("1")

    /** The reported account's handle. */
    private val target =
        report.target.author.handle
            .toString()

    /** The reporter's handle. */
    private val reporter =
        report.reporter.author.handle
            .toString()

    /** The report with one note on it. */
    private val noted =
        report.copy(
            notes =
                listOf(
                    AdminReportNote(
                        id = "n1",
                        content = "looked",
                        createdAt = Instant.fromEpochSeconds(1_700_000_000),
                        authorNickname = "mod",
                    ),
                ),
        )

    /** What the screen asked for, in order. */
    private val calls = mutableListOf<String>()

    /** What the screen can ask for; a test may swap it while the screen is up. */
    private var actions by mutableStateOf(
        ReportActions(
            onBack = { calls += "back" },
            onRetry = { calls += "retry" },
            onSetState = { calls += "set ${it.name}" },
            onAssignToSelf = { calls += "assign" },
            onUnassign = { calls += "unassign" },
            onAddNote = { calls += "add" },
            onDeleteNote = { calls += "delete $it" },
            onDismissError = { calls += "dismiss" },
        ),
    )

    /** Shows the screen holding [state]. */
    private fun show(state: ReportUiState = ReportUiState(report = report, isLoading = false)) {
        val draft = TextFieldState()
        compose.setContent {
            WiredTheme {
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

    /** Taps what says [text]. */
    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
    }

    @Test
    fun `shows who was reported, by whom and why`() {
        show()
        // The reported post names its author too, after the account row.
        compose.onAllNodesWithText(target).onFirst().assertIsDisplayed()
        compose.onNodeWithText(reporter).assertIsDisplayed()
        compose.onNodeWithText("spam").assertIsDisplayed()
        compose.onNodeWithText("[open]").assertIsDisplayed()
        compose.onNodeWithText("> reported posts").assertIsDisplayed()
        compose.onNodeWithText("no notes yet.").assertIsDisplayed()
    }

    @Test
    fun `an open report can be resolved or closed`() {
        show()
        tap("[resolve]")
        tap("[close without action]")
        assertEquals(listOf("set Resolved", "set Closed"), calls)
        compose.onNodeWithText("[reopen]").assertDoesNotExist()
    }

    @Test
    fun `a handled report can be reopened`() {
        show(ReportUiState(report = report.copy(state = AdminReportState.Closed), isLoading = false))
        compose.onNodeWithText("[resolve]").assertDoesNotExist()
        tap("[reopen]")
        assertEquals(listOf("set Open"), calls)
    }

    @Test
    fun `buttons are disabled while a change is on its way`() {
        show(ReportUiState(report = noted, isLoading = false, isBusy = true))
        listOf("[resolve]", "[close without action]", "[assign to me]", "[delete note]", "[add note]")
            .forEach { compose.onNodeWithText(it).assertIsNotEnabled() }
    }

    @Test
    fun `an unassigned report can be taken`() {
        show()
        compose.onNodeWithText("nobody has it yet").assertIsDisplayed()
        tap("[assign to me]")
        assertEquals(listOf("assign"), calls)
    }

    @Test
    fun `an assigned report can be let go`() {
        val moderator = SampleData.adminUser("5")
        show(ReportUiState(report = report.copy(assignee = moderator), isLoading = false))
        compose.onNodeWithText("assigned to ${moderator.author.handle}").assertIsDisplayed()
        tap("[unassign]")
        assertEquals(listOf("unassign"), calls)
    }

    @Test
    fun `servers without assignment show no assignment`() {
        show(ReportUiState(report = report.copy(isAssignable = false), isLoading = false))
        compose.onNodeWithText("[assign to me]").assertDoesNotExist()
        compose.onNodeWithText("nobody has it yet").assertDoesNotExist()
    }

    @Test
    fun `notes are listed and a new one is added`() {
        show(ReportUiState(report = noted, isLoading = false))
        compose.onNodeWithText("looked").assertIsDisplayed()
        compose.onNodeWithText("mod").assertIsDisplayed()
        compose.onNodeWithText("no notes yet.").assertDoesNotExist()
        tap("[add note]")
        assertEquals(listOf("add"), calls)
    }

    @Test
    fun `deleting a note asks first`() {
        show(ReportUiState(report = noted, isLoading = false))
        tap("[delete note]")
        compose.onNodeWithText("> delete this note?").assertIsDisplayed()
        tap("[never mind]")
        compose.onNodeWithText("> delete this note?").assertDoesNotExist()
        assertEquals(emptyList<String>(), calls)
        tap("[delete note]")
        compose.onAllNodesWithText("[delete note]").onLast().performClick()
        compose.onNodeWithText("> delete this note?").assertDoesNotExist()
        assertEquals(listOf("delete n1"), calls)
    }

    @Test
    fun `servers without notes show no notes`() {
        show(ReportUiState(report = report.copy(hasNoteSupport = false), isLoading = false))
        compose.onNodeWithText("> moderator notes").assertDoesNotExist()
        compose.onNodeWithText("[add note]").assertDoesNotExist()
    }

    @Test
    fun `a failed load offers a retry`() {
        show(ReportUiState(report = null, isLoading = false, error = SessionError.NotFound))
        tap("[retry]")
        tap("[dismiss]")
        assertEquals(listOf("retry", "dismiss"), calls)
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    @Test
    fun `a failed change offers no retry`() {
        show(ReportUiState(report = report, isLoading = false, error = SessionError.Forbidden))
        compose.onNodeWithText("[retry]").assertDoesNotExist()
        tap("[dismiss]")
        assertEquals(listOf("dismiss"), calls)
    }

    @Test
    fun `tapping an account opens its admin page when the app has one`() {
        show()
        compose.onAllNodesWithText(target).onFirst().performClick()
        tap(reporter)
        assertEquals(emptyList<String>(), calls)
        actions = actions.copy(onOpenUser = { calls += "open $it" })
        compose.waitForIdle()
        compose.onAllNodesWithText(target).onFirst().performClick()
        tap(reporter)
        assertEquals(listOf("open 9", "open 2"), calls)
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), calls)
    }

    @Test
    fun `a report without a comment says so`() {
        show(ReportUiState(report = report.copy(comment = ""), isLoading = false))
        compose.onNodeWithText("they wrote nothing.").assertIsDisplayed()
    }

    @Test
    fun `a report without posts shows no posts section`() {
        show(ReportUiState(report = report.copy(posts = emptyList()), isLoading = false))
        compose.onNodeWithText("spam").assertIsDisplayed()
        compose.onNodeWithText("> reported posts").assertDoesNotExist()
    }

    @Test
    fun `loading shows a spinner`() {
        show(ReportUiState())
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
        compose.onNodeWithText("> reported account").assertDoesNotExist()
    }
}
