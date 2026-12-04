package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.nowplaying.PlayerMode

/** The apps seen playing, each with a button that moves it to its next mode. */
@Composable
internal fun PlayersSection(
    state: AutoScrobbleSettingsUiState,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PromptHeader(title = stringResource(R.string.autoscrobble_players_header))
        if (state.players.isEmpty()) {
            BodyText(text = stringResource(R.string.autoscrobble_players_empty))
        } else {
            state.players.forEach { player ->
                PlayerModeRow(player = player, onSetPlayerMode = actions.onSetPlayerMode)
            }
        }
    }
}

/** One app's name and the button showing its mode. */
@Composable
private fun PlayerModeRow(
    player: PlayerRow,
    onSetPlayerMode: (String, PlayerMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val word =
        stringResource(
            when (player.mode) {
                PlayerMode.Always -> R.string.autoscrobble_mode_always
                PlayerMode.Ask -> R.string.autoscrobble_mode_ask
                PlayerMode.Never -> R.string.autoscrobble_mode_never
            },
        )
    val description = stringResource(R.string.autoscrobble_player_mode, player.label, word)
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = player.label,
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyLarge,
        )
        BracketButton(
            label = word,
            onClick = { onSetPlayerMode(player.packageName, player.mode.next()) },
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

/** The mode a tap moves an app to. */
private fun PlayerMode.next(): PlayerMode =
    when (this) {
        PlayerMode.Always -> PlayerMode.Ask
        PlayerMode.Ask -> PlayerMode.Never
        PlayerMode.Never -> PlayerMode.Always
    }
