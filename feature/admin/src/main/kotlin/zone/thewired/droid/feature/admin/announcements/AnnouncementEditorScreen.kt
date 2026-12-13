package zone.thewired.droid.feature.admin.announcements

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.admin.R
import java.time.ZoneId

/** The space at the sides of the form. */
private val FORM_SIDE_PADDING = 16.dp

/** The smallest the all-day row is, so it is always big enough to tap. */
private val MIN_SWITCH_HEIGHT = 48.dp

/** How many lines the text field shows before anything is typed. */
private const val TEXT_MIN_LINES = 3

/** The time a problem message shows as an example; it is what a field accepts, so it is never translated. */
private const val TIME_EXAMPLE = "2026-12-24 18:00"

/** The announcement editor: text, start and end times in [zone], the all-day switch and save. */
@Composable
public fun AnnouncementEditorScreen(
    account: String?,
    isEditing: Boolean,
    state: AnnouncementEditorUiState,
    fields: AnnouncementEditorFields,
    actions: AnnouncementEditorActions,
    modifier: Modifier = Modifier,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
    ) {
        val title = if (isEditing) R.string.admin_announcement_edit_title else R.string.admin_announcement_new
        ScreenHeader(title = stringResource(title), onBack = actions.onBack, account = account)
        // Read here, not inside the banner, so the screen itself redraws when the text is emptied or first typed.
        val isRetryable = isEditing && fields.text.text.isEmpty()
        EditorErrors(state = state, isRetryable = isRetryable, actions = actions)
        EditorForm(state = state, fields = fields, actions = actions, zone = zone)
    }
}

/**
 * What the editor found wrong or, when nothing, what went wrong on the server; draws nothing when all is well.
 * A retry is offered when [isRetryable]: an edited announcement has no text yet, which is after it failed to load.
 */
@Composable
private fun EditorErrors(
    state: AnnouncementEditorUiState,
    isRetryable: Boolean,
    actions: AnnouncementEditorActions,
    modifier: Modifier = Modifier,
) {
    val problem = state.problem
    Column(modifier = modifier) {
        if (problem != null) {
            val message = stringResource(problem.messageRes(), TIME_EXAMPLE)
            ErrorBanner(message = message, onDismiss = actions.onDismissError)
        } else {
            state.error?.let { error ->
                ErrorBanner(
                    message = error.label(),
                    onDismiss = actions.onDismissError,
                    onRetry = actions.onRetry.takeIf { isRetryable },
                    retryLabel = stringResource(R.string.admin_report_retry),
                )
            }
        }
    }
}

/** The fields, the zone their times are in, the all-day switch and the save button. */
@Composable
private fun EditorForm(
    state: AnnouncementEditorUiState,
    fields: AnnouncementEditorFields,
    actions: AnnouncementEditorActions,
    zone: ZoneId,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = FORM_SIDE_PADDING)) {
        OutlinedTextField(
            state = fields.text,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.admin_announcement_text)) },
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = TEXT_MIN_LINES),
        )
        TimeField(field = fields.starts, label = R.string.admin_announcement_starts)
        TimeField(field = fields.ends, label = R.string.admin_announcement_ends)
        Text(
            text = stringResource(R.string.admin_announcement_zone, zone.id),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
        AllDayRow(isAllDay = state.isAllDay, onToggle = actions.onSetAllDay)
        BracketButton(
            label = stringResource(R.string.admin_emoji_save),
            onClick = actions.onSave,
            enabled = !state.isBusy && !state.isLoading,
        )
    }
}

/** A full-width field for a typed time, named by [label]. */
@Composable
private fun TimeField(
    field: TextFieldState,
    @StringRes label: Int,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        state = field,
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

/** The switch that makes only the dates count; the whole row toggles it. */
@Composable
private fun AllDayRow(
    isAllDay: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_SWITCH_HEIGHT)
                .toggleable(value = isAllDay, role = Role.Switch, onValueChange = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.admin_announcement_all_day_switch),
            // The label wraps instead of squeezing the switch out.
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
        Switch(checked = isAllDay, onCheckedChange = null)
    }
}
