package zone.thewired.droid.feature.compose

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.ServerLimits

/** The space between the parts of the poll editor. */
private val POLL_GAP = 8.dp

/** The corner radius of the editor's border. */
private val POLL_CORNER = 4.dp

/**
 * The editor of [poll]: a field for each option, buttons to add an option, pick how long the poll stays
 * open, allow several choices and drop the poll. [limits] says how many options and which durations fit.
 */
@Composable
internal fun PollEditor(
    poll: PollEditorState,
    limits: ServerLimits,
    actions: PollActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = WiredTheme.colors.borderIdle, shape = RoundedCornerShape(POLL_CORNER))
                .padding(POLL_GAP),
        verticalArrangement = Arrangement.spacedBy(POLL_GAP),
    ) {
        poll.options.forEachIndexed { index, option ->
            PollOptionField(
                index = index,
                text = option,
                isRemovable = poll.options.size > POLL_MIN_OPTIONS,
                actions = actions,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(POLL_GAP), verticalAlignment = Alignment.CenterVertically) {
            BracketButton(
                label = stringResource(R.string.compose_add_option),
                onClick = actions.onAddOption,
                enabled = poll.options.size < limits.maxPollOptions,
            )
            PollDurationPicker(
                durationSeconds = poll.durationSeconds,
                limits = limits,
                onSelect = actions.onDurationChange,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(POLL_GAP), verticalAlignment = Alignment.CenterVertically) {
            BracketButton(
                label = stringResource(R.string.compose_multiple),
                onClick = actions.onToggleMultiple,
                isActive = poll.isMultipleChoice,
            )
            BracketButton(label = stringResource(R.string.compose_remove_poll), onClick = actions.onRemove)
        }
    }
}

/** The field for the option at [index] with [text], and a button to remove it when [isRemovable]. */
@Composable
private fun PollOptionField(
    index: Int,
    text: String,
    isRemovable: Boolean,
    actions: PollActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(POLL_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { actions.onOptionChange(index, it) },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.poll_option_hint, index + 1)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (isRemovable) {
            BracketButton(
                label = stringResource(R.string.compose_remove),
                onClick = { actions.onRemoveOption(index) },
            )
        }
    }
}
