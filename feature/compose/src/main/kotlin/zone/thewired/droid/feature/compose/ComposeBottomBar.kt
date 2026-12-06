package zone.thewired.droid.feature.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.GlyphToolRow
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.emoji.EmojiPickerSheet
import java.time.ZoneId
import kotlin.time.Instant

/** The space between the bar's controls. */
private val BAR_GAP = 4.dp

/** The space beside the bar's content. */
private val BAR_PADDING = 12.dp

/** How few characters left make the counter announce itself. */
private const val LOW_REMAINING = 20

/**
 * The composer's bottom bar: on one row the content warning switch, the Markdown switch where the server
 * formats Markdown, the visibility picker, except on an edit the language picker, the media button, where
 * the server takes polls, the poll button, and except on an edit the schedule button, on the next how many
 * characters are left and the send button, and below it, while a draft with something in it cannot be sent,
 * a line that says why, all driven by [state] and [actions]. The schedule pickers start from [now] and work
 * in [zone].
 */
@Composable
internal fun ComposeBottomBar(
    state: ComposeUiState,
    actions: ComposeActions,
    now: Instant,
    zone: ZoneId,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = BAR_PADDING)) {
        ToolRow(state = state, actions = actions, now = now, zone = zone)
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
        if (!state.isSending) {
            state.sendBlocker()?.reason()?.let { SendBlockedLine(reason = stringResource(it)) }
        }
    }
}

/** The line under the send button that gives the [reason] the post cannot be sent. */
@Composable
private fun SendBlockedLine(
    reason: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = reason,
        modifier = modifier.fillMaxWidth(),
        color = WiredTheme.colors.dim,
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.labelMedium,
    )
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
    val label =
        when {
            state.isSending -> R.string.compose_sending
            state.scheduledAt != null -> R.string.compose_send_later
            else -> R.string.compose_send
        }
    GlyphButton(
        glyph = if (state.isSending || state.isProcessingMedia) Glyph.Hourglass else Glyph.Send,
        label = stringResource(label),
        onClick = onSend,
        modifier = modifier,
        enabled = state.canSend(),
    )
}

/**
 * The buttons that shape the post, driven by [state] and [actions], on one row whose glyphs shrink to fit;
 * only on a very narrow screen does it wrap. The schedule pickers start from [now] and work in [zone].
 */
@Composable
private fun ToolRow(
    state: ComposeUiState,
    actions: ComposeActions,
    now: Instant,
    zone: ZoneId,
    modifier: Modifier = Modifier,
) {
    // Keep the tools drawn here in step with ComposeUiState.toolCount(), which counts them for the row.
    GlyphToolRow(toolCount = state.toolCount(), modifier = modifier) {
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
        // A saved edit carries no language, so offering one there would promise a change that never happens.
        if (!state.isEdit) {
            LanguagePicker(state = state, onSelect = actions.onSelectLanguage)
        }
        GlyphButton(
            glyph = Glyph.Media,
            label = stringResource(R.string.compose_add_media),
            onClick = actions.media.onAdd,
            enabled = state.mediaSlots > 0,
        )
        if (state.isPollAvailable) {
            GlyphButton(
                glyph = Glyph.Poll,
                label = stringResource(R.string.compose_add_poll),
                onClick = actions.poll.onAdd,
                enabled = state.isPollAllowed,
            )
        }
        if (!state.isEdit) {
            ScheduleTool(
                isScheduled = state.scheduledAt != null,
                now = now,
                zone = zone,
                onPick = actions.schedule.onPick,
            )
        }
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

/**
 * How many characters are left, dim, or in the error colour once there are too many. TalkBack reads it as a
 * sentence, and announces changes once [LOW_REMAINING] or fewer are left.
 */
@Composable
private fun RemainingCount(
    remaining: Int,
    modifier: Modifier = Modifier,
) {
    val description =
        if (remaining < 0) {
            pluralStringResource(id = R.plurals.compose_over_description, count = -remaining, -remaining)
        } else {
            pluralStringResource(id = R.plurals.compose_remaining_description, count = remaining, remaining)
        }
    Text(
        text = remaining.toString(),
        modifier =
            modifier.semantics {
                contentDescription = description
                if (remaining <= LOW_REMAINING) liveRegion = LiveRegionMode.Polite
            },
        color = if (remaining < 0) WiredTheme.colors.error else WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelLarge,
    )
}
