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

/** How far the checkbox that sends an app's name sits in from the app's own. */
private val NAME_ROW_INDENT = 32.dp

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

/** What sending an app's name means, then the apps that are not off, each ticked when [account] takes its listens. */
@Composable
private fun AccountPlayers(
    account: AccountRow,
    state: AutoScrobbleSettingsUiState,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(start = 16.dp)) {
        BodyText(text = stringResource(R.string.autoscrobble_send_app_name_body))
        state.players
            .filter { it.mode != PlayerMode.Never }
            .forEach { player -> AccountPlayer(account = account, player = player, actions = actions) }
    }
}

/** The checkbox of [player] for [account] and, while ticked, the one that sends its name. */
@Composable
private fun AccountPlayer(
    account: AccountRow,
    player: PlayerRow,
    actions: AutoScrobbleSettingsActions,
    modifier: Modifier = Modifier,
) {
    val isTaken = player.packageName in account.players
    Column(modifier = modifier.fillMaxWidth()) {
        CheckboxRow(
            label = player.label,
            isChecked = isTaken,
            onCheckedChange = { actions.onSetAccountPlayer(account.key, player.packageName, it) },
        )
        if (isTaken) {
            CheckboxRow(
                label = stringResource(R.string.autoscrobble_send_app_name, player.label),
                isChecked = player.packageName in account.namedPlayers,
                onCheckedChange = { actions.onSetAccountPlayerNamed(account.key, player.packageName, it) },
                modifier = Modifier.padding(start = NAME_ROW_INDENT),
            )
        }
    }
}
