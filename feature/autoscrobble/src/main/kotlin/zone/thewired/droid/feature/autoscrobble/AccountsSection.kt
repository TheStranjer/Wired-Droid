package zone.thewired.droid.feature.autoscrobble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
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

/** A labelled checkbox whose whole row toggles it, at least 48dp tall. */
@Composable
private fun CheckboxRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = isChecked, role = Role.Checkbox, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = isChecked, onCheckedChange = null)
        Text(
            text = label,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
