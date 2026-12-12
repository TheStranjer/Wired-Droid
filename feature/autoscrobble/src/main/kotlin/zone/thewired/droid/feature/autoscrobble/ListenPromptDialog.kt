package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space between the pop-up's fields. */
private val FIELD_GAP = 8.dp

/** The pop-up that shows [state] for the reader to correct, then post or skip, through [actions]. */
@Composable
internal fun ListenPromptDialog(
    state: ListenPromptUiState,
    actions: ListenPromptActions,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = actions.onLater,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.autoscrobble_post),
                onClick = actions.onPost,
                enabled = state.isPostable,
            )
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.autoscrobble_skip), onClick = actions.onSkip)
        },
        title = { PromptHeader(title = stringResource(R.string.autoscrobble_check_title)) },
        text = { ListenFields(state = state, actions = actions) },
    )
}

/** The fields of [state] to verify and the accounts it goes to; scrolls when the screen is too short. */
@Composable
private fun ListenFields(
    state: ListenPromptUiState,
    actions: ListenPromptActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(FIELD_GAP),
    ) {
        ListenField(
            value = state.title,
            label = stringResource(R.string.autoscrobble_field_title),
            onValueChange = actions.onTitleChange,
        )
        ListenField(
            value = state.artist,
            label = stringResource(R.string.autoscrobble_field_artist),
            onValueChange = actions.onArtistChange,
        )
        ListenField(
            value = state.album,
            label = stringResource(R.string.autoscrobble_field_album),
            onValueChange = actions.onAlbumChange,
        )
        Text(
            text = stringResource(R.string.autoscrobble_posts_to, state.accounts.joinToString(separator = ", ")),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** A one-line field named [label] that holds [value] and reports changes through [onValueChange]. */
@Composable
private fun ListenField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = label) },
        singleLine = true,
    )
}
