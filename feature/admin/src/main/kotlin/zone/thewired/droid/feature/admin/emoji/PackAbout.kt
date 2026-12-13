package zone.thewired.droid.feature.admin.emoji

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R

/** The space at the sides of the section. */
private val ABOUT_SIDE_PADDING = 16.dp

/** The smallest the share row is, so it is always big enough to tap. */
private val MIN_SWITCH_HEIGHT = 48.dp

/** How many lines the description field grows to before it scrolls. */
private const val DESCRIPTION_MAX_LINES = 3

/** What the pack says about itself: its fields, whether it is shared, and the button that saves them. */
@Composable
internal fun PackAbout(
    state: EmojiPackUiState,
    fields: EmojiPackFields,
    actions: EmojiPackActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = ABOUT_SIDE_PADDING)) {
        PromptHeader(title = stringResource(R.string.admin_emoji_about))
        PackField(
            field = fields.description,
            label = R.string.admin_config_instance_description,
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = DESCRIPTION_MAX_LINES),
        )
        PackField(field = fields.license, label = R.string.admin_emoji_license)
        PackField(field = fields.homepage, label = R.string.admin_emoji_homepage)
        PackField(field = fields.fallbackSource, label = R.string.admin_emoji_fallback)
        ShareRow(isShared = state.isSharedDraft, onToggle = actions.onSetShared)
        BracketButton(
            label = stringResource(R.string.admin_emoji_save),
            onClick = actions.onSave,
            enabled = !state.isBusy && state.pack != null,
        )
    }
}

/** A full-width field holding [field], named by [label]. */
@Composable
private fun PackField(
    field: TextFieldState,
    @StringRes label: Int,
    modifier: Modifier = Modifier,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
) {
    OutlinedTextField(
        state = field,
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        lineLimits = lineLimits,
    )
}

/** The switch that lets other servers download the pack; the whole row toggles it. */
@Composable
private fun ShareRow(
    isShared: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_SWITCH_HEIGHT)
                .toggleable(value = isShared, role = Role.Switch, onValueChange = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.admin_emoji_share),
            // The label wraps instead of squeezing the switch out.
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
        Switch(checked = isShared, onCheckedChange = null)
    }
}
