package zone.thewired.droid.feature.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.emoji.EmojiPickerSheet

/** The space between the bar's controls. */
private val BAR_GAP = 4.dp

/** The space beside the bar's content. */
private val BAR_PADDING = 12.dp

/**
 * The composer's bottom bar: on one row the content warning switch, the Markdown switch where the server
 * formats Markdown, the visibility picker and the media and poll buttons, on the next how many characters
 * are left and the send button, all driven by [state] and [actions].
 */
@Composable
internal fun ComposeBottomBar(
    state: ComposeUiState,
    actions: ComposeActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = BAR_PADDING)) {
        ToolRow(state = state, actions = actions)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BAR_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.attachments.isNotEmpty()) {
                GlyphButton(
                    glyph = if (state.isSensitive) Glyph.MediaHidden else Glyph.MediaShown,
                    label = stringResource(R.string.compose_sensitive),
                    onClick = actions.media.onToggleSensitive,
                    isActive = state.isSensitive,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            RemainingCount(remaining = state.remaining)
            SendButton(state = state, onSend = actions.onSend)
        }
    }
}

/**
 * The send button, enabled while [state] can be sent; it shows an hourglass while the post is being sent
 * or the server processes a file.
 */
@Composable
private fun SendButton(
    state: ComposeUiState,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlyphButton(
        glyph = if (state.isSending || state.isProcessingMedia) Glyph.Hourglass else Glyph.Send,
        label = stringResource(if (state.isSending) R.string.compose_sending else R.string.compose_send),
        onClick = onSend,
        modifier = modifier,
        enabled = state.canSend(),
    )
}

/**
 * The buttons that shape the post, driven by [state] and [actions]; on a screen too narrow for all of
 * them they wrap, so each keeps its full touch target.
 */
@Composable
private fun ToolRow(
    state: ComposeUiState,
    actions: ComposeActions,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(BAR_GAP)) {
        GlyphButton(
            glyph = Glyph.ContentWarning,
            label = stringResource(R.string.compose_cw),
            onClick = actions.onToggleSpoiler,
            isActive = state.isSpoilerShown,
        )
        if (state.isMarkdownAvailable) {
            GlyphButton(
                glyph = Glyph.Markdown,
                label = stringResource(R.string.compose_markdown),
                onClick = actions.onToggleMarkdown,
                isActive = state.isMarkdown,
            )
        }
        VisibilityPicker(state = state, onSelect = actions.onSelectVisibility)
        GlyphButton(
            glyph = Glyph.Media,
            label = stringResource(R.string.compose_add_media),
            onClick = actions.media.onAdd,
            enabled = state.mediaSlots > 0,
        )
        GlyphButton(
            glyph = Glyph.Poll,
            label = stringResource(R.string.compose_add_poll),
            onClick = actions.poll.onAdd,
            enabled = state.isPollAllowed,
        )
        EmojiTool(text = actions.fields.text)
    }
}

/** The emoji button, and the picker it opens; a pick is inserted into [text] at the cursor. */
@Composable
private fun EmojiTool(
    text: TextFieldState,
    modifier: Modifier = Modifier,
) {
    var isPickerOpen by rememberSaveable { mutableStateOf(false) }
    GlyphButton(
        glyph = Glyph.Emoji,
        label = stringResource(R.string.compose_emoji),
        onClick = { isPickerOpen = true },
        modifier = modifier,
    )
    if (isPickerOpen) {
        EmojiPickerSheet(
            onPick = { choice ->
                isPickerOpen = false
                text.insertEmoji(choice)
            },
            onDismiss = { isPickerOpen = false },
        )
    }
}

/** How many characters are left, dim, or in the error colour once there are too many. */
@Composable
private fun RemainingCount(
    remaining: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = remaining.toString(),
        modifier = modifier,
        color = if (remaining < 0) WiredTheme.colors.error else WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelLarge,
    )
}
