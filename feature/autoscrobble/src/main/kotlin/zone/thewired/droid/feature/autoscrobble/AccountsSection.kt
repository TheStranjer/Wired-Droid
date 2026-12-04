package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.nowplaying.PlayerMode

/** The signed-in accounts: which take listens, and from which apps. */
@Composable
internal fun AccountsSection(
    state: AutoScrobbleSettingsUiState,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PromptHeader(title = stringResource(R.string.autoscrobble_accounts_header))
        state.accounts.forEach { account ->
            SettingSwitch(
                label = account.handle,
                isChecked = account.isOn,
                onCheckedChange = { actions.onSetAccountOn(account.key, it) },
            )
            if (account.isOn) {
                AccountPlayers(account = account, state = state, actions = actions)
            }
        }
    }
}

/** The apps that are not off, each ticked when [account] takes its listens. */
@Composable
private fun AccountPlayers(
    account: AccountRow,
    state: AutoScrobbleSettingsUiState,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(start = 16.dp)) {
        state.players
            .filter { it.mode != PlayerMode.Never }
            .forEach { player ->
                CheckboxRow(
                    label = player.label,
                    isChecked = player.packageName in account.players,
                    onCheckedChange = { actions.onSetAccountPlayer(account.key, player.packageName, it) },
                )
            }
    }
}
