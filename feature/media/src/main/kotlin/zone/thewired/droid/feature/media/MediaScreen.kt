package zone.thewired.droid.feature.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space beside the top bar's content. */
private val BAR_PADDING = 12.dp

/**
 * The full-screen media viewer for [state]: a top bar with a close button, a page per attachment
 * to swipe through, and the description of the shown one below. [onRetry] fetches the post again
 * after a failure; [playerFactory] makes the players of videos and sounds.
 */
@Composable
internal fun MediaScreen(
    state: MediaUiState,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    playerFactory: PlayerFactory = ExoPlayerFactory,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        if (state is MediaUiState.Loaded) {
            LoadedMedia(
                state = state,
                onClose = onClose,
                modifier = Modifier.weight(1f),
                playerFactory = playerFactory,
            )
        } else {
            MediaTopBar(onClose = onClose)
            StatusMessage(state = state, onRetry = onRetry)
        }
    }
}

/** The note shown while the media is not there: that it is loading or, with a retry button, that it failed. */
@Composable
private fun StatusMessage(
    state: MediaUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state is MediaUiState.Failed) {
        Message(text = stringResource(R.string.media_failed), modifier = modifier) {
            BracketButton(label = stringResource(R.string.media_retry), onClick = onRetry)
        }
    } else {
        Message(text = stringResource(R.string.media_loading), modifier = modifier)
    }
}

/** The top bar: the close button at the start and, when there is one, [position] at the end. */
@Composable
internal fun MediaTopBar(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    position: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = BAR_PADDING),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphButton(glyph = Glyph.Close, label = stringResource(R.string.media_close), onClick = onClose)
        position?.let {
            Text(text = it, color = WiredTheme.colors.accent, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** A centred note in the body area, with [action] under it. */
@Composable
private fun Message(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().padding(BAR_PADDING),
        verticalArrangement = Arrangement.spacedBy(BAR_PADDING, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = text, color = WiredTheme.colors.foreground, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}
