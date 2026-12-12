package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R
import kotlin.time.Instant

/** The space around the screen's content. */
private val SCREEN_PADDING = 16.dp

/** The space between the parts of the screen. */
private val SPACING = 8.dp

/**
 * One report, as [state] holds it: who was reported and by whom, what they wrote, the reported posts, the buttons
 * that resolve, close or reopen it and that assign it, and the moderator notes with [noteDraft] for a new one.
 * While [ReportUiState.isBusy] every button is disabled. [now] dates the posts and notes.
 */
@Composable
public fun ReportScreen(
    state: ReportUiState,
    noteDraft: TextFieldState,
    account: String?,
    now: Instant,
    actions: ReportActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(SCREEN_PADDING),
        verticalArrangement = Arrangement.spacedBy(SPACING),
    ) {
        ScreenHeader(
            title = stringResource(R.string.admin_report_title),
            onBack = actions.onBack,
            account = account,
        )
        state.error?.let { error ->
            ErrorBanner(
                message = error.label(),
                onRetry = actions.onRetry.takeIf { state.report == null },
                onDismiss = actions.onDismissError,
                retryLabel = stringResource(R.string.admin_report_retry),
            )
        }
        val report = state.report
        if (report != null) {
            ReportBody(report = report, noteDraft = noteDraft, isBusy = state.isBusy, now = now, actions = actions)
        } else if (state.isLoading) {
            CircularProgressIndicator(color = WiredTheme.colors.accent)
        }
    }
}

/** The sections of a loaded [report], leaving out what it or its server does not have. */
@Composable
private fun ReportBody(
    report: AdminReport,
    noteDraft: TextFieldState,
    isBusy: Boolean,
    now: Instant,
    actions: ReportActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SPACING)) {
        ReportPeople(report = report, onOpenUser = actions.onOpenUser)
        ReportComment(report = report, now = now)
        if (report.posts.isNotEmpty()) {
            ReportPosts(report = report, now = now)
        }
        ReportStateButtons(state = report.state, isBusy = isBusy, onSetState = actions.onSetState)
        if (report.isAssignable) {
            ReportAssignment(report = report, isBusy = isBusy, actions = actions)
        }
        if (report.hasNoteSupport) {
            ReportNotes(report = report, noteDraft = noteDraft, isBusy = isBusy, now = now, actions = actions)
        }
    }
}
