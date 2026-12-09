package zone.thewired.droid.feature.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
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
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space around and between the parts of a note. */
private val BAR_PADDING = 12.dp

/**
 * The full-screen media viewer for [state]: a header with a back button and the active account's
 * [accountHandle], a page per attachment to swipe through, and the description of the shown one below.
 * [onRetry] fetches the post again after a failure; [playerFactory] makes the players of videos and sounds.
 */
@Composable
internal fun MediaScreen(
    state: MediaUiState,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
    playerFactory: PlayerFactory = ExoPlayerFactory,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        if (state is MediaUiState.Loaded) {
            LoadedMedia(
                state = state,
                onClose = onClose,
                accountHandle = accountHandle,
                modifier = Modifier.weight(1f),
                playerFactory = playerFactory,
            )
        } else {
            MediaTopBar(onClose = onClose, accountHandle = accountHandle)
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

/**
 * The top bar: back, the title with [position] when there is one, the active account's [accountHandle], and
 * the actions on what is shown, its [content].
 */
@Composable
internal fun MediaTopBar(
    onClose: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
    position: String? = null,
    content: @Composable RowScope.() -> Unit = {},
) {
    val title = stringResource(R.string.media_header)
    ScreenHeader(
        title = position?.let { stringResource(R.string.media_header_position, title, it) } ?: title,
        onBack = onClose,
        account = accountHandle,
        modifier = modifier,
        content = content,
    )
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
